import { Injectable } from '@angular/core';
import { Observable, from, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { ApiService, ApisResponse } from './api_service';
import { IClip, IClipSaveData } from '../apis/clip';

// Branching on environment.hasBackend
@Injectable({
    providedIn: 'root'
})
export class ClipService {
    private cache: Promise<IClip[]> | null = null;

    constructor(private api: ApiService) { }

    getClips(queries: { category: string; search: string; lang: string; recheck: boolean; }): Observable<IClip[]> {
        let result: Observable<IClip[]>;

        if (environment.hasBackend) {
            result = this.api.clip.getClips(queries).pipe(map((res) => {
                return res.data;
            }));
        } else {
            result = from(this.loadLocal()).pipe(map((all) => {
                return this.filterClips(all, queries);
            }));
        }

        return result.pipe(catchError((err) => {
            console.error('视频列表加载失败', err);
            return of<IClip[]>([]);
        }));
    }

    createClip(data: IClipSaveData): Observable<ApisResponse<number>> {
        return this.api.clip.postCreate(data);
    }

    updateClip(data: IClipSaveData): Observable<ApisResponse<number>> {
        return this.api.clip.putUpdate(data);
    }

    deleteClip(queries: { id: number; }): Observable<ApisResponse<string>> {
        return this.api.clip.requestDelete(queries);
    }

    // The local file is fetched once, later calls are served from memory
    private loadLocal(): Promise<IClip[]> {
        if (!this.cache) {
            // The local file has no database id, so the array index stands in as the trackBy key
            this.cache = fetch('/resources/data_clip/clip.json').then((res) => {
                return res.json();
            }).then((all) => {
                return all.map((item: IClip, index: number) => {
                    return Object.assign(item, { id: index });
                });
            });
        }
        return this.cache;
    }

    // 本地模式没有SQL，分类筛选和标题搜索在这里模拟，口径与后端保持一致
    private filterClips(all: IClip[], queries: { category: string; search: string; lang: string; }): IClip[] {
        const keyword = queries.search.trim().toLowerCase();
        return all.filter((item) => {
            const inCategory = queries.category === '' || item.category === queries.category;
            const title = (item.title[queries.lang] || '').toLowerCase();
            return inCategory && (keyword === '' || title.indexOf(keyword) >= 0);
        });
    }
}
