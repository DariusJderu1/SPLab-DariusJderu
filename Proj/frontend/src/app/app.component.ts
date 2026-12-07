import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RoadmapListItem, RoadmapsApiService } from './roadmaps-api.service';

@Component({
    selector: 'app-root',
    imports: [FormsModule],
    templateUrl: './app.component.html',
    styleUrl: './app.component.css'
})
export class AppComponent implements OnInit
{
    private readonly roadmapsApi = inject(RoadmapsApiService);

    protected readonly roadmaps = signal<RoadmapListItem[]>([]);
    protected readonly loading = signal(false);
    protected readonly creating = signal(false);
    protected readonly loadError = signal('');
    protected readonly createError = signal('');
    protected title = '';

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
}
