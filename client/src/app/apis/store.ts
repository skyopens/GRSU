import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApisResponse, EncryptedPayload } from '../data/api_service';

export interface StoreI18nText {
    'zh_CN': string;
    'en_US': string;
    'ru_RU': string;
    'be_BY': string;
}

export interface StoreItem {
    id?: number;
    picture: string;
    name: StoreI18nText;
    desc: StoreI18nText;
    amount: number;
    unit: string;
    price_normal: number;
    price_member: number;
    price_list?: { currency: string; type: string; price: string; }[];
    text_unit?: string;
}

export interface StoreItemSaveData {
    id?: number;
    tab: string;
    sub: string;
    name: StoreI18nText;
    desc: StoreI18nText;
    picture?: string;
    amount: number;
    unit: string;
    price_normal: number;
    price_member: number;
}

export interface IStoreSub {
    key: string;
    title: StoreI18nText;
    data: StoreItem[];
}

// 后端返回的是密文信封，解密统一放在 StoreService 里做，这里只声明密文类型
export type StoreResponse = ApisResponse<EncryptedPayload>;

export function loadStoreApi(http: HttpClient, baseURL: string) {
    return {
        getSubs(queries: { tab: string; }): Observable<StoreResponse> {
            return http.get<StoreResponse>(`${baseURL}/apis/store/subs`, { params: queries });
        },

        // pageSize 由前端决定，两种模式共用同一个值；后端把它写进 SQL 的 LIMIT
        getData(queries: {
            tab: string;
            sub: string;
            pageSize: number;
            currentPage: number;
            search: string;
            orderBy: string;
            lang: string;
        }): Observable<StoreResponse> {
            const queriesFMT = Object.assign(queries, {
                pageSize: queries.pageSize.toString(),
                currentPage: queries.currentPage.toString()
            });
            return http.get<StoreResponse>(`${baseURL}/apis/store/items`, { params: queriesFMT });
        },

        postCreate(data: StoreItemSaveData): Observable<ApisResponse<number>> {
            return http.post<ApisResponse<number>>(`${baseURL}/apis/store/items`, data);
        },

        putUpdate(data: StoreItemSaveData): Observable<ApisResponse<number>> {
            return http.put<ApisResponse<number>>(`${baseURL}/apis/store/items`, data);
        },

        requestDelete(queries: { id: number; }): Observable<ApisResponse<string>> {
            return http.delete<ApisResponse<string>>(`${baseURL}/apis/store/items`, { params: { id: queries.id.toString() } });
        }
    };
}