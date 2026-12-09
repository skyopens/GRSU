import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApisResponse } from '../data/api_service';

export interface ClipI18nText {
    'zh_CN': string;
    'en_US': string;
    'ru_RU': string;
    'be_BY': string;
}

// id and category come from table columns, the rest is flattened out of the payload
export interface IClip {
    id: number;
    category: string;
    title: ClipI18nText;
    desc: ClipI18nText;
    platform: 'youtube' | 'bilibili' | 'mp4';
    src: string;
    poster: string;
    prohibited?: boolean;
}

export interface IClipSaveData {
    id?: number;
    category: string;
    title: ClipI18nText;
    desc: ClipI18nText;
    platform: 'youtube' | 'bilibili';
    src: string;
    poster: string;
}

// The clip list uses a plain envelope
export type ClipListResponse = ApisResponse<IClip[]>;

export interface ClipApi {
    getClips(queries: { category: string; search: string; lang: string; recheck: boolean; }): Observable<ClipListResponse>;
    postCreate(data: IClipSaveData): Observable<ApisResponse<number>>;
    putUpdate(data: IClipSaveData): Observable<ApisResponse<number>>;
    requestDelete(queries: { id: number; }): Observable<ApisResponse<string>>;
}

export function loadClipApi(http: HttpClient, baseURL: string): ClipApi {
    return {
        getClips(queries: { category: string; search: string; lang: string; recheck: boolean; }): Observable<ClipListResponse> {
            const queriesParams = Object.assign(queries, { recheck: queries.recheck.toString() });
            return http.get<ClipListResponse>(`${baseURL}/apis/clips`, { params: queriesParams });
        },

        postCreate(data: IClipSaveData): Observable<ApisResponse<number>> {
            return http.post<ApisResponse<number>>(`${baseURL}/apis/clips`, data);
        },

        putUpdate(data: IClipSaveData): Observable<ApisResponse<number>> {
            return http.put<ApisResponse<number>>(`${baseURL}/apis/clips`, data);
        },

        requestDelete(queries: { id: number; }): Observable<ApisResponse<string>> {
            return http.delete<ApisResponse<string>>(`${baseURL}/apis/clips`, { params: { id: queries.id.toString() } });
        }
    };
}
