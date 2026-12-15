import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApisResponse } from '../data/api_service';

// One row of the user table; the password hash never leaves the backend
export interface IUserItem {
    id: number;
    username: string;
    displayName: string;
    type: number;
}

export interface IUserCreate {
    username: string;
    displayName: string;
    password: string;
}

// The username cannot be changed, an empty password means "keep the current one"
export interface IUserUpdate {
    id: number;
    displayName: string;
    password: string;
}

export interface UserApi {
    getUsers(): Observable<ApisResponse<IUserItem[]>>;
    postCreate(data: IUserCreate): Observable<ApisResponse<string>>;
    putUpdate(data: IUserUpdate): Observable<ApisResponse<string>>;
    requestDelete(queries: { id: number; }): Observable<ApisResponse<string>>;
}

export function loadUserApi(http: HttpClient, baseURL: string): UserApi {
    return {
        getUsers(): Observable<ApisResponse<IUserItem[]>> {
            return http.get<ApisResponse<IUserItem[]>>(`${baseURL}/apis/users`);
        },

        postCreate(data: IUserCreate): Observable<ApisResponse<string>> {
            return http.post<ApisResponse<string>>(`${baseURL}/apis/users`, data);
        },

        putUpdate(data: IUserUpdate): Observable<ApisResponse<string>> {
            return http.put<ApisResponse<string>>(`${baseURL}/apis/users`, data);
        },

        requestDelete(queries: { id: number; }): Observable<ApisResponse<string>> {
            return http.delete<ApisResponse<string>>(`${baseURL}/apis/users`, { params: { id: queries.id.toString() } });
        }
    };
}
