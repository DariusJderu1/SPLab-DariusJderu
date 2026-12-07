import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface RoadmapListItem
{
    id: number;
    title: string;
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

    createRoadmap(title: string): Observable<RoadmapListItem>
    {
        return this.http.post<RoadmapListItem>(this.url, { title });
    }
}
