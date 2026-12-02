import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApisResponse } from '../data/api_service';

// 登录成功后后端返回的账户信息，token 需原样放进 Authorization: Bearer 头
// Account fields returned after a successful login; the token goes into the Authorization header.
export interface IAuthInfo {
    token: string;
    displayName: string;
    type: number;
    expiresAt: string;
}

export interface AuthApi {
    login(data: { username: string; password: string; }): Observable<ApisResponse<IAuthInfo>>;
    logout(): Observable<ApisResponse<string>>;
}

export function loadAuthApi(http: HttpClient, baseURL: string): AuthApi {
    return {
        login(data: { username: string; password: string; }): Observable<ApisResponse<IAuthInfo>> {
            return http.post<ApisResponse<IAuthInfo>>(`${baseURL}/apis/auth/login`, data);
        },
        logout(): Observable<ApisResponse<string>> {
            return http.post<ApisResponse<string>>(`${baseURL}/apis/auth/logout`, {});
        }
    };
}
