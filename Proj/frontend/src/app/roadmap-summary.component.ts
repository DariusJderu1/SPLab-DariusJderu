import { DecimalPipe } from '@angular/common';
import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ProgressStrategy, RoadmapNode, RoadmapSummary, RoadmapsApiService } from './roadmaps-api.service';

@Component({
    selector: 'app-roadmap-summary',
    imports: [DecimalPipe, FormsModule],
    templateUrl: './roadmap-summary.component.html',
    styleUrl: './roadmap-summary.component.css'
})
export class RoadmapSummaryComponent
{
    readonly roadmapId = input.required<number>();
    readonly scope = input.required<RoadmapNode>();

    private readonly roadmapsApi = inject(RoadmapsApiService);
    protected readonly strategy = signal<ProgressStrategy>('activities');
    protected readonly summary = signal<RoadmapSummary | null>(null);
    protected readonly error = signal('');

    constructor()
    {
        effect(onCleanup =>
        {
            const roadmapId = this.roadmapId();
            const scope = this.scope();
            const strategy = this.strategy();
            this.summary.set(null);
            this.error.set('');

            const request = this.roadmapsApi.getSummary(roadmapId, scope, strategy).subscribe({
                next: summary => this.summary.set(summary),
                error: () => this.error.set('Sumarul nu a putut fi incarcat.')
            });

            onCleanup(() => request.unsubscribe());
        });
    }
}
