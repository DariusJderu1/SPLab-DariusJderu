import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { RoadmapTreeComponent } from './roadmap-tree.component';
import { RoadmapListItem, RoadmapNode, RoadmapNodeType, RoadmapsApiService } from './roadmaps-api.service';

@Component({
    selector: 'app-root',
    imports: [FormsModule, RoadmapTreeComponent],
    templateUrl: './app.component.html',
    styleUrl: './app.component.css'
})
export class AppComponent implements OnInit
{
    private readonly roadmapsApi = inject(RoadmapsApiService);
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
                const detail = error.error?.detail;
                this.createError.set(typeof detail === 'string' ? detail : 'Planul nu a putut fi creat.');
                this.creating.set(false);
            }
        });
    }

    protected selectRoadmap(id: number): void
    {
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
}
