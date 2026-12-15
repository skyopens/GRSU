import { Injectable } from '@angular/core';
import { Observable, of } from 'rxjs';
import { catchError, finalize, map } from 'rxjs/operators';
import { HttpClient } from '@angular/common/http';
import { environment } from 'src/environments/environment';
import { UserRole } from './auth_roles';
import { loadAuthApi, IAuthInfo, IAccountInfo, IAccountUpdate } from '../apis/auth';
import { ApisResponse } from '../data/api_service';

export interface ISignInCredentials {
    username: string;
    password: string;
}

// localStorage keys are fixed here on purpose, not added to environment.
export const TOKEN_KEY = 'auth_token';
export const INFO_KEY = 'auth_info';

@Injectable({ providedIn: 'root' })
export class AuthService {
    auth: ReturnType<typeof loadAuthApi>;

    constructor(private http: HttpClient) {
        this.auth = loadAuthApi(this.http, environment.baseURL);
    }

    // Account page data for the logged-in administrator.
    getAccount(): Observable<ApisResponse<IAccountInfo>> {
        const result = this.auth.getAccount();
        return result;
    }

    updateAccount(data: IAccountUpdate): Observable<ApisResponse<IAccountInfo>> {
        const result = this.auth.updateAccount(data).pipe(
            map((res) => {
                const info = this.getInfo();
                if (info) {
                    info.displayName = res.data.displayName;
                    localStorage.setItem(INFO_KEY, JSON.stringify(info));
                }
                return res;
            })
        );
        return result;
    }

    // Backend token login
    login(credentials: ISignInCredentials): Observable<IAuthInfo> {
        const result = this.auth.login({ username: credentials.username, password: credentials.password }).pipe(
            map((res) => {
                localStorage.setItem(TOKEN_KEY, res.data.token);
                localStorage.setItem(INFO_KEY, JSON.stringify(res.data));
                return res.data;
            })
        );
        return result;
    }

    // The stored token, or null when not logged in.
    getToken(): string {
        const result = localStorage.getItem(TOKEN_KEY);
        return result;
    }

    // The stored account info, or null when not logged in.
    getInfo(): IAuthInfo {
        let result: IAuthInfo = null;
        const raw = localStorage.getItem(INFO_KEY);
        if (raw) {
            try {
                result = JSON.parse(raw);
            } catch (error) {
                result = null;
            }
        }
        return result;
    }

    // Whether a session is stored.
    isLoggedIn(): boolean {
        const result = this.getToken() != null;
        return result;
    }

    // Logout: removes the server session, then clears the local storage either way.
    logout(): Observable<boolean> {
        let result: Observable<boolean>;
        if (this.getToken() == null) {
            result = of(true);
        } else {
            result = this.auth.logout().pipe(
                map(() => {
                    return true;
                }),
                catchError(() => {
                    return of(true);
                }),
                finalize(() => {
                    this.clearLocal();
                })
            );
        }
        return result;
    }

    // Called on logout: clears the local session without a backend call.
    clearLocal(): void {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(INFO_KEY);
    }

    // sidebar菜单过滤/topnav用：登录账号按type映射角色（0 owner、1 user、其他guest），
    // 未登录时固定为访客guest；始终返回带role的对象，保证未登录访客的菜单过滤不崩
    async getUser(): Promise<any> {
        let result = null;
        const info = this.getInfo();
        if (info) {
            result = Object.assign({}, info, {
                role: info.type === UserRole.Owner ? UserRole.Owner : info.type === UserRole.User ? UserRole.User : UserRole.Guest
            });
        } else {
            result = { role: UserRole.Guest };
        }
        return result;
    }
}
