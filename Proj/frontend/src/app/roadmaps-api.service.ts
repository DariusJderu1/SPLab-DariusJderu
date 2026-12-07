import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface RoadmapListItem
{
    id: number;
    title: string;
}

export type RoadmapNodeType = 'ROADMAP' | 'MODULE' | 'LESSON' | 'EXERCISE' | 'RESOURCE' | 'NOTE';

export interface RoadmapNode extends RoadmapListItem
{
    type: RoadmapNodeType;
    content?: string;
    url?: string;
    estimatedDurationMinutes?: number;
    completed?: boolean;
    children: RoadmapNode[];
}

@Injectable({ providedIn: 'root' })
export class RoadmapsApiService
{
    private readonly http = inject(HttpClient);
    private readonly url = '/api/roadmaps';

    listRoadmaps(): Observable<RoadmapListItem[]>
    {
        return this.http.get<RoadmapListItem[]>(this.url);
    }

    getRoadmap(id: number): Observable<RoadmapNode>
    {
        return this.http.get<RoadmapNode>(`${this.url}/${id}`);
    }

    createRoadmap(title: string): Observable<RoadmapListItem>
    {
        return this.http.post<RoadmapListItem>(this.url, { title });
    }
}
