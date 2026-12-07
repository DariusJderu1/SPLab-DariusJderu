import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit, computed, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { NodeFormComponent, NodeFormValue } from './node-form.component';
import { RoadmapSummaryComponent } from './roadmap-summary.component';
import { RoadmapTreeComponent } from './roadmap-tree.component';
import { RoadmapListItem, RoadmapNode, RoadmapNodeType, RoadmapsApiService } from './roadmaps-api.service';

@Component({
    selector: 'app-root',
    imports: [FormsModule, NodeFormComponent, RoadmapSummaryComponent, RoadmapTreeComponent],
    templateUrl: './app.component.html',
    styleUrl: './app.component.css'
})
export class AppComponent implements OnInit, OnDestroy
{
    private readonly roadmapsApi = inject(RoadmapsApiService);
    private readonly treeComponent = viewChild(RoadmapTreeComponent);
    private events?: Subscription;
    private listRequest?: Subscription;
    private treeRequest?: Subscription;
    private refreshListPending = false;
    private refreshTreePending = false;

    protected readonly roadmaps = signal<RoadmapListItem[]>([]);
    protected readonly loading = signal(false);
    protected readonly creating = signal(false);
    protected readonly loadError = signal('');
    protected readonly createError = signal('');
    protected title = '';

    protected readonly selectedRoadmapId = signal<number | null>(null);
    protected readonly roadmapTree = signal<RoadmapNode | null>(null);
    protected readonly selectedNode = signal<RoadmapNode | null>(null);
    protected readonly summaryScope = computed(() =>
    {
        const node = this.selectedNode();
        return node?.type === 'MODULE' ? node : null;
    });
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
        this.events = this.roadmapsApi.watchChanges().subscribe(roadmapId =>
        {
            this.refreshListPending = true;
            if(roadmapId === null || roadmapId === this.selectedRoadmapId())
                this.refreshTreePending = true;

            this.refreshPendingChanges();
        });
    }

    ngOnDestroy(): void
    {
        this.events?.unsubscribe();
        this.listRequest?.unsubscribe();
        this.treeRequest?.unsubscribe();
    }

    protected loadRoadmaps(background = false): void
    {
        this.listRequest?.unsubscribe();
        if(!background)
        {
            this.loading.set(true);
            this.loadError.set('');
        }

        this.listRequest = this.roadmapsApi.listRoadmaps().subscribe({
            next: roadmaps =>
            {
                this.roadmaps.set(roadmaps);
                this.loadError.set('');
                this.loading.set(false);
            },
            error: () =>
            {
                if(!background || this.loading())
                    this.loadError.set('Lista planurilor nu a putut fi incarcata.');
                this.loading.set(false);
            }
        });
    }

    protected createRoadmap(): void
    {
        const title = this.title.trim();
        if(!title || this.loading() || this.creating() || this.nodeBusy() || this.loadError())
            return;

        this.creating.set(true);
        this.pauseBackgroundRefresh();
        this.createError.set('');

        this.roadmapsApi.createRoadmap(title).subscribe({
            next: roadmap =>
            {
                this.roadmaps.update(roadmaps => [...roadmaps, roadmap]);
                this.title = '';
                this.creating.set(false);
                this.refreshPendingChanges();
            },
            error: (error: HttpErrorResponse) =>
            {
                this.createError.set(this.getErrorMessage(error, 'Planul nu a putut fi creat.'));
                this.creating.set(false);
                this.refreshPendingChanges();
            }
        });
    }

    protected selectRoadmap(id: number): void
    {
        if(this.nodeBusy())
            return;

        this.closeNodeForm();
        this.cancelDelete();
        this.selectedRoadmapId.set(id);
        this.roadmapTree.set(null);
        this.selectedNode.set(null);
        this.loadTree(id, false);
    }

    private loadTree(id: number, preserveSelection: boolean): void
    {
        this.treeRequest?.unsubscribe();
        if(!this.roadmapTree())
        {
            this.treeError.set('');
            this.treeLoading.set(true);
        }

        this.treeRequest = this.roadmapsApi.getRoadmap(id).subscribe({
            next: roadmap =>
            {
                const selectedId = preserveSelection ? this.selectedNode()?.id : undefined;
                const selected = selectedId === undefined ? roadmap : this.findTreeNode(roadmap, selectedId);
                if(!selected)
                {
                    this.closeNodeForm();
                    this.cancelDelete();
                }

                this.roadmapTree.set(roadmap);
                this.selectedNode.set(selected ?? roadmap);
                this.treeError.set('');
                this.treeLoading.set(false);
            },
            error: (error: HttpErrorResponse) =>
            {
                if(preserveSelection && error.status === 404)
                    this.clearSelectedRoadmap();
                else if(!preserveSelection || !this.roadmapTree())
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
        if(!roadmap || !node || !mode || this.nodeBusy() || this.creating())
            return;

        this.startNodeAction();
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
                this.closeNodeForm();
                this.finishNodeAction();
            },
            error: (error: HttpErrorResponse) =>
            {
                this.nodeSaveError.set(this.getErrorMessage(error, 'Elementul nu a putut fi salvat.'));
                this.finishNodeAction();
            }
        });
    }

    protected toggleCompleted(event: Event): void
    {
        // Caseta reflecta starea confirmata de server.
        event.preventDefault();
        const roadmap = this.roadmapTree();
        const node = this.selectedNode();
        if(!roadmap || !node || node.completed === undefined || this.nodeBusy() || this.creating())
            return;

        this.startNodeAction();
        this.nodeActionError.set('');
        this.roadmapsApi.updateNode(roadmap.id, node.id, { completed: !node.completed }).subscribe({
            next: updatedNode =>
            {
                this.roadmapTree.set(this.updateTreeNode(roadmap, node.id, () => updatedNode));
                this.selectedNode.set(updatedNode);
                this.finishNodeAction();
            },
            error: (error: HttpErrorResponse) =>
            {
                this.nodeActionError.set(this.getErrorMessage(error, 'Starea activitatii nu a putut fi salvata.'));
                this.finishNodeAction();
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
        if(!roadmap || !node || !this.confirmingDelete() || this.nodeBusy() || this.creating())
            return;

        const deletingRoadmap = node.id === roadmap.id;
        const request = deletingRoadmap
            ? this.roadmapsApi.deleteRoadmap(roadmap.id)
            : this.roadmapsApi.deleteNode(roadmap.id, node.id);

        this.startNodeAction();
        this.nodeActionError.set('');
        request.subscribe({
            next: () =>
            {
                if(deletingRoadmap)
                {
                    this.roadmaps.update(roadmaps => roadmaps.filter(item => item.id !== roadmap.id));
                    this.clearSelectedRoadmap();
                }
                else
                {
                    const updatedTree = this.removeTreeNode(roadmap, node.id);
                    this.roadmapTree.set(updatedTree);
                    this.selectedNode.set(updatedTree);
                }

                this.cancelDelete();
                this.finishNodeAction();
            },
            error: (error: HttpErrorResponse) =>
            {
                this.nodeActionError.set(this.getErrorMessage(error, 'Stergerea a esuat.'));
                this.finishNodeAction();
            }
        });
    }

    private startNodeAction(): void
    {
        this.nodeBusy.set(true);
        this.pauseBackgroundRefresh();
    }

    private finishNodeAction(): void
    {
        this.nodeBusy.set(false);
        this.refreshPendingChanges();
    }

    private pauseBackgroundRefresh(): void
    {
        // Un raspuns pornit inainte de salvare poate contine date vechi.
        if(this.listRequest && !this.listRequest.closed && !this.loading())
        {
            this.listRequest.unsubscribe();
            this.refreshListPending = true;
        }
        if(this.treeRequest && !this.treeRequest.closed && this.roadmapTree())
        {
            this.treeRequest.unsubscribe();
            this.refreshTreePending = true;
        }
    }

    private refreshPendingChanges(): void
    {
        if(this.nodeBusy() || this.creating())
            return;

        if(this.refreshListPending)
        {
            this.refreshListPending = false;
            this.loadRoadmaps(true);
        }
        if(this.refreshTreePending)
        {
            this.refreshTreePending = false;
            const id = this.selectedRoadmapId();
            if(id !== null)
                this.loadTree(id, true);
        }
    }

    private clearSelectedRoadmap(): void
    {
        this.roadmapTree.set(null);
        this.selectedRoadmapId.set(null);
        this.selectedNode.set(null);
        this.closeNodeForm();
        this.cancelDelete();
    }

    private findTreeNode(root: RoadmapNode, id: number): RoadmapNode | undefined
    {
        if(root.id === id)
            return root;

        for(const child of root.children)
        {
            const match = this.findTreeNode(child, id);
            if(match)
                return match;
        }

        return undefined;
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
