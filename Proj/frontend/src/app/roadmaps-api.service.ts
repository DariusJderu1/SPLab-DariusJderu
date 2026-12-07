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

export type ProgressStrategy = 'activities' | 'duration';

export interface RoadmapSummary
{
    totalActivities: number;
    completedActivities: number;
    totalEstimatedMinutes: number;
    remainingEstimatedMinutes: number;
    strategy: ProgressStrategy;
    progressPercentage: number;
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

    getSummary(roadmapId: number, scope: RoadmapNode, strategy: ProgressStrategy): Observable<RoadmapSummary>
    {
        const roadmapUrl = `${this.url}/${roadmapId}`;
        const summaryUrl = scope.type === 'MODULE'
            ? `${roadmapUrl}/nodes/${scope.id}/summary`
            : `${roadmapUrl}/summary`;

        return this.http.get<RoadmapSummary>(summaryUrl, { params: { strategy } });
    }

    watchChanges(): Observable<number | null>
    {
        return new Observable(subscriber =>
        {
            const retryDelay = 3000;
            // Backendul trimite heartbeat la fiecare 15 secunde.
            const inactivityTimeout = 35000;
            let source: EventSource | null = null;
            let timer: ReturnType<typeof setTimeout> | undefined;

            const reconnect = () =>
            {
                source?.close();
                source = null;
                clearTimeout(timer);
                timer = setTimeout(connect, retryDelay);
            };

            const resetInactivityTimer = () =>
            {
                clearTimeout(timer);
                timer = setTimeout(reconnect, inactivityTimeout);
            };

            const connect = () =>
            {
                const connection = new EventSource(`${this.url}/events`);
                source = connection;
                resetInactivityTimer();

                connection.addEventListener('error', reconnect);
                connection.addEventListener('heartbeat', resetInactivityTimer);
                connection.addEventListener('open', () =>
                {
                    resetInactivityTimer();
                    subscriber.next(null);
                });
                connection.addEventListener('roadmap-changed', (event: MessageEvent<string>) =>
                {
                    resetInactivityTimer();
                    try
                    {
                        const change = JSON.parse(event.data);
                        if(Number.isInteger(change?.roadmapId))
                            subscriber.next(change.roadmapId);
                    }
                    catch
                    {
                        // Ignoram mesajele care nu contin un eveniment valid.
                    }
                });
            };

            connect();

            return () =>
            {
                clearTimeout(timer);
                source?.close();
            };
        });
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
