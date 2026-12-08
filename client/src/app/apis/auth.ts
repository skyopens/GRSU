import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApisResponse } from '../data/api_service';

export interface IAuthInfo {
    token: string;
    displayName: string;
    type: number;
    expiresAt: string;
}

export interface IAccountInfo {
    username: string;
    displayName: string;
}

export interface IAccountUpdate {
    displayName: string;
    currentPassword: string;
    password: string;
    passwordAgain: string;
}

export interface AuthApi {
    login(data: { username: string; password: string; }): Observable<ApisResponse<IAuthInfo>>;
    logout(): Observable<ApisResponse<string>>;
    getAccount(): Observable<ApisResponse<IAccountInfo>>;
    updateAccount(data: IAccountUpdate): Observable<ApisResponse<IAccountInfo>>;
}

export function loadAuthApi(http: HttpClient, baseURL: string): AuthApi {
    return {
        login(data: { username: string; password: string; }): Observable<ApisResponse<IAuthInfo>> {
            return http.post<ApisResponse<IAuthInfo>>(`${baseURL}/apis/auth/login`, data);
        },
        logout(): Observable<ApisResponse<string>> {
            return http.post<ApisResponse<string>>(`${baseURL}/apis/auth/logout`, {});
        },
        getAccount(): Observable<ApisResponse<IAccountInfo>> {
            return http.get<ApisResponse<IAccountInfo>>(`${baseURL}/apis/auth/account`);
        },
        updateAccount(data: IAccountUpdate): Observable<ApisResponse<IAccountInfo>> {
            return http.put<ApisResponse<IAccountInfo>>(`${baseURL}/apis/auth/account`, data);
        }
    };
}
