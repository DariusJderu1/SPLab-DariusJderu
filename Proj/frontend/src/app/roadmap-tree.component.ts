import { NgTemplateOutlet } from '@angular/common';
import { Component, input, output, signal } from '@angular/core';
import { RoadmapNode } from './roadmaps-api.service';

@Component({
    selector: 'app-roadmap-tree',
    imports: [NgTemplateOutlet],
    templateUrl: './roadmap-tree.component.html',
    styleUrl: './roadmap-tree.component.css'
})
export class RoadmapTreeComponent
{
    readonly roadmap = input.required<RoadmapNode>();
    readonly selectedId = input<number>();
    readonly disabled = input(false);
    readonly nodeSelected = output<RoadmapNode>();
    protected readonly expandedIds = signal<Set<number>>(new Set());

    expandModule(id: number): void
    {
        this.expandedIds.update(current => new Set(current).add(id));
    }

    protected toggleModule(id: number): void
    {
        this.expandedIds.update(current =>
        {
            const expanded = new Set(current);
            if(expanded.has(id))
                expanded.delete(id);
            else
                expanded.add(id);

            return expanded;
        });
    }
}
