import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApisResponse } from '../data/api_service';

export interface IMemory {
    id: number;
    nickname: string;
    content: string;
    createdAt: string;
}

// A card on the page, with additional the position and zoom state compared to the interface
export interface IMemoryCard extends IMemory {
    left: number;
    top: number;
    z: number;
    open: boolean;
    anim: boolean;
}

export interface IMemoryCreate {
    nickname: string;
    content: string;
}

export interface MemoryApi {
    getMemories(): Observable<ApisResponse<IMemory[]>>;
    postCreate(data: IMemoryCreate): Observable<ApisResponse<number>>;
    requestDelete(queries: { id: number; }): Observable<ApisResponse<string>>;
}

export function loadMemoryApi(http: HttpClient, baseURL: string): MemoryApi {
    return {
        getMemories(): Observable<ApisResponse<IMemory[]>> {
            return http.get<ApisResponse<IMemory[]>>(`${baseURL}/apis/memories`);
        },

        postCreate(data: IMemoryCreate): Observable<ApisResponse<number>> {
            return http.post<ApisResponse<number>>(`${baseURL}/apis/memories`, data);
        },

        requestDelete(queries: { id: number; }): Observable<ApisResponse<string>> {
            return http.delete<ApisResponse<string>>(`${baseURL}/apis/memories`, { params: { id: queries.id.toString() } });
        }
    };
}