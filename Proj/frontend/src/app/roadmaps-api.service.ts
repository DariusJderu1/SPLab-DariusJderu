import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface RoadmapListItem
{
    id: number;
    title: string;
}

export type RoadmapNodeType = 'ROADMAP' | 'MODULE' | 'LESSON' | 'EXERCISE' | 'RESOURCE' | 'NOTE';
export type EditableNodeType = Exclude<RoadmapNodeType, 'ROADMAP'>;

export interface NodeFields
{
    title: string;
    content?: string;
    url?: string;
    estimatedDurationMinutes?: number;
}

export interface CreateNodeRequest extends NodeFields
{
    parentId: number;
    type: EditableNodeType;
}

export type UpdateNodeRequest = Partial<NodeFields> & { completed?: boolean };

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

    addNode(roadmapId: number, request: CreateNodeRequest): Observable<RoadmapNode>
    {
        return this.http.post<RoadmapNode>(`${this.url}/${roadmapId}/nodes`, request);
    }

    updateNode(roadmapId: number, nodeId: number, request: UpdateNodeRequest): Observable<RoadmapNode>
    {
        return this.http.patch<RoadmapNode>(`${this.url}/${roadmapId}/nodes/${nodeId}`, request);
    }

    deleteRoadmap(roadmapId: number): Observable<void>
    {
        return this.http.delete<void>(`${this.url}/${roadmapId}`);
    }

    deleteNode(roadmapId: number, nodeId: number): Observable<void>
    {
        return this.http.delete<void>(`${this.url}/${roadmapId}/nodes/${nodeId}`);
    }
}
