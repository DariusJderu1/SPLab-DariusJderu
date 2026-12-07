import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { NodeFormComponent, NodeFormValue } from './node-form.component';
import { RoadmapTreeComponent } from './roadmap-tree.component';
import { RoadmapListItem, RoadmapNode, RoadmapNodeType, RoadmapsApiService } from './roadmaps-api.service';

@Component({
    selector: 'app-root',
    imports: [FormsModule, NodeFormComponent, RoadmapTreeComponent],
    templateUrl: './app.component.html',
    styleUrl: './app.component.css'
})
export class AppComponent implements OnInit
{
    private readonly roadmapsApi = inject(RoadmapsApiService);
    private readonly treeComponent = viewChild(RoadmapTreeComponent);
    private treeRequest?: Subscription;

    protected readonly roadmaps = signal<RoadmapListItem[]>([]);
    protected readonly loading = signal(false);
    protected readonly creating = signal(false);
    protected readonly loadError = signal('');
    protected readonly createError = signal('');
    protected title = '';

    protected readonly selectedRoadmapId = signal<number | null>(null);
    protected readonly roadmapTree = signal<RoadmapNode | null>(null);
    protected readonly selectedNode = signal<RoadmapNode | null>(null);
    protected readonly treeLoading = signal(false);
    protected readonly treeError = signal('');
    protected readonly nodeFormMode = signal<'add' | 'edit' | null>(null);
    protected readonly nodeBusy = signal(false);
    protected readonly nodeSaveError = signal('');
    protected readonly confirmingDelete = signal(false);
    protected readonly nodeActionError = signal('');
    protected readonly nodeTypeLabels: Record<RoadmapNodeType, string> = {
        ROADMAP: 'Plan',
        MODULE: 'Modul',
        LESSON: 'Lectie',
        EXERCISE: 'Exercitiu',
        RESOURCE: 'Resursa',
        NOTE: 'Notita'
    };

    ngOnInit(): void
    {
        this.loadRoadmaps();
    }

    protected loadRoadmaps(): void
    {
        this.loading.set(true);
        this.loadError.set('');

        this.roadmapsApi.listRoadmaps().subscribe({
            next: roadmaps =>
            {
                this.roadmaps.set(roadmaps);
                this.loading.set(false);
            },
            error: () =>
            {
                this.loadError.set('Lista planurilor nu a putut fi incarcata.');
                this.loading.set(false);
            }
        });
    }

    protected createRoadmap(): void
    {
        const title = this.title.trim();
        if(!title || this.loading() || this.creating() || this.loadError())
            return;

        this.creating.set(true);
        this.createError.set('');

        this.roadmapsApi.createRoadmap(title).subscribe({
            next: roadmap =>
            {
                this.roadmaps.update(roadmaps => [...roadmaps, roadmap]);
                this.title = '';
                this.creating.set(false);
            },
            error: (error: HttpErrorResponse) =>
            {
                this.createError.set(this.getErrorMessage(error, 'Planul nu a putut fi creat.'));
                this.creating.set(false);
            }
        });
    }

    protected selectRoadmap(id: number): void
    {
        if(this.nodeBusy())
            return;

        this.closeNodeForm();
        this.cancelDelete();
        this.treeRequest?.unsubscribe();
        this.selectedRoadmapId.set(id);
        this.roadmapTree.set(null);
        this.selectedNode.set(null);
        this.treeError.set('');
        this.treeLoading.set(true);

        this.treeRequest = this.roadmapsApi.getRoadmap(id).subscribe({
            next: roadmap =>
            {
                this.roadmapTree.set(roadmap);
                this.selectedNode.set(roadmap);
                this.treeLoading.set(false);
            },
            error: () =>
            {
                this.treeError.set('Planul nu a putut fi incarcat.');
                this.treeLoading.set(false);
            }
        });
    }

    protected selectNode(node: RoadmapNode): void
    {
        if(this.nodeBusy())
            return;

        this.closeNodeForm();
        this.cancelDelete();
        this.selectedNode.set(node);
    }

    protected openNodeForm(mode: 'add' | 'edit'): void
    {
        this.nodeSaveError.set('');
        this.nodeActionError.set('');
        this.nodeFormMode.set(mode);
    }

    protected closeNodeForm(): void
    {
        this.nodeFormMode.set(null);
        this.nodeSaveError.set('');
    }

    protected saveNode(value: NodeFormValue): void
    {
        const roadmap = this.roadmapTree();
        const node = this.selectedNode();
        const mode = this.nodeFormMode();
        if(!roadmap || !node || !mode || this.nodeBusy())
            return;

        this.nodeBusy.set(true);
        this.nodeSaveError.set('');

        const { type, ...fields } = value;
        const request = mode === 'add'
            ? this.roadmapsApi.addNode(roadmap.id, { parentId: node.id, type, ...fields })
            : this.roadmapsApi.updateNode(roadmap.id, node.id, fields);

        request.subscribe({
            next: savedNode =>
            {
                const update = mode === 'add'
                    ? (parent: RoadmapNode) => ({ ...parent, children: [...parent.children, savedNode] })
                    : () => savedNode;

                this.roadmapTree.set(this.updateTreeNode(roadmap, node.id, update));
                if(mode === 'add')
                    this.treeComponent()?.expandModule(node.id);
                this.selectedNode.set(savedNode);
                this.nodeBusy.set(false);
                this.closeNodeForm();
            },
            error: (error: HttpErrorResponse) =>
            {
                this.nodeSaveError.set(this.getErrorMessage(error, 'Elementul nu a putut fi salvat.'));
                this.nodeBusy.set(false);
            }
        });
    }

    protected toggleCompleted(event: Event): void
    {
        // Caseta reflecta starea confirmata de server.
        event.preventDefault();
        const roadmap = this.roadmapTree();
        const node = this.selectedNode();
        if(!roadmap || !node || node.completed === undefined || this.nodeBusy())
            return;

        this.nodeBusy.set(true);
        this.nodeActionError.set('');
        this.roadmapsApi.updateNode(roadmap.id, node.id, { completed: !node.completed }).subscribe({
            next: updatedNode =>
            {
                this.roadmapTree.set(this.updateTreeNode(roadmap, node.id, () => updatedNode));
                this.selectedNode.set(updatedNode);
                this.nodeBusy.set(false);
            },
            error: (error: HttpErrorResponse) =>
            {
                this.nodeActionError.set(this.getErrorMessage(error, 'Starea activitatii nu a putut fi salvata.'));
                this.nodeBusy.set(false);
            }
        });
    }

    protected confirmDelete(): void
    {
        this.nodeActionError.set('');
        this.confirmingDelete.set(true);
    }

    protected cancelDelete(): void
    {
        this.confirmingDelete.set(false);
        this.nodeActionError.set('');
    }

    protected deleteSelectedNode(): void
    {
        const roadmap = this.roadmapTree();
        const node = this.selectedNode();
        if(!roadmap || !node || !this.confirmingDelete() || this.nodeBusy())
            return;

        const deletingRoadmap = node.id === roadmap.id;
        const request = deletingRoadmap
            ? this.roadmapsApi.deleteRoadmap(roadmap.id)
            : this.roadmapsApi.deleteNode(roadmap.id, node.id);

        this.nodeBusy.set(true);
        this.nodeActionError.set('');
        request.subscribe({
            next: () =>
            {
                if(deletingRoadmap)
                {
                    this.roadmaps.update(roadmaps => roadmaps.filter(item => item.id !== roadmap.id));
                    this.roadmapTree.set(null);
                    this.selectedRoadmapId.set(null);
                    this.selectedNode.set(null);
                }
                else
                {
                    const updatedTree = this.removeTreeNode(roadmap, node.id);
                    this.roadmapTree.set(updatedTree);
                    this.selectedNode.set(updatedTree);
                }

                this.cancelDelete();
                this.nodeBusy.set(false);
            },
            error: (error: HttpErrorResponse) =>
            {
                this.nodeActionError.set(this.getErrorMessage(error, 'Stergerea a esuat.'));
                this.nodeBusy.set(false);
            }
        });
    }

    private removeTreeNode(root: RoadmapNode, id: number): RoadmapNode
    {
        const children = root.children.filter(node => node.id !== id)
            .map(node => this.removeTreeNode(node, id));

        return { ...root, children };
    }

    private getErrorMessage(error: HttpErrorResponse, fallback: string): string
    {
        const detail = error.error?.detail;
        return typeof detail === 'string' ? detail : fallback;
    }

    private updateTreeNode(node: RoadmapNode, id: number, update: (match: RoadmapNode) => RoadmapNode): RoadmapNode
    {
        if(node.id === id)
            return update(node);

        return { ...node, children: node.children.map(child => this.updateTreeNode(child, id, update)) };
    }
}
