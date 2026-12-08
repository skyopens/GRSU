import { Injectable } from '@angular/core';
import { AngularFireAuth } from '@angular/fire/auth';
import { from, Observable, of } from 'rxjs';
import { catchError, finalize, map } from 'rxjs/operators';
import { HttpClient } from '@angular/common/http';
import { environment } from 'src/environments/environment';
import { getUserRole } from 'src/app/utils/util';
import { UserRole } from './auth_roles';
import { loadAuthApi, IAuthInfo, IAccountInfo, IAccountUpdate } from '../apis/auth';
import { ApisResponse } from '../data/api_service';

export interface ISignInCredentials {
    username: string;
    password: string;
}

export interface ICreateCredentials {
    email: string;
    password: string;
    displayName: string;
}

export interface IPasswordReset {
    code: string;
    newPassword: string;
}

// localStorage keys are fixed here on purpose, not added to environment.
export const TOKEN_KEY = 'auth_token';
export const INFO_KEY = 'auth_info';

@Injectable({ providedIn: 'root' })
export class AuthService {
    auth: ReturnType<typeof loadAuthApi>;

    constructor(private fireAuth: AngularFireAuth, private http: HttpClient) {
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

    // Firebase login below ships with the template; pages no longer call it.
    firebaseSignIn(credentials: { email: string; password: string; }): Promise<any> {
        return this.fireAuth
            .signInWithEmailAndPassword(credentials.email, credentials.password)
            .then(({ user }) => {
                return user;
            });
    }

    firebaseSignOut(): Observable<void> {
        return from(this.fireAuth.signOut());
    }

    register(credentials: ICreateCredentials): Promise<any> {
        return this.fireAuth
            .createUserWithEmailAndPassword(credentials.email, credentials.password)
            .then(async ({ user }) => {
                user.updateProfile({
                    displayName: credentials.displayName,
                });
                this.fireAuth.updateCurrentUser(user);
                return user;
            });
    }

    sendPasswordEmail(email): Promise<boolean> {
        return this.fireAuth.sendPasswordResetEmail(email).then(() => {
            return true;
        });
    }

    resetPassword(credentials: IPasswordReset): Promise<void> {
        return this.fireAuth
            .confirmPasswordReset(credentials.code, credentials.newPassword)
            .then((data) => {
                return data;
            });
    }

    // 兼容旧调用方（sidebar 菜单过滤 / topnav）：本地有 token 会话时按 type 映射成模板角色，
    // 否则回退到 Firebase 用户；始终返回带 role 的对象，保证未登录访客的菜单过滤不崩
    async getUser(): Promise<any> {
        let result = null;
        const info = this.getInfo();
        if (info) {
            result = Object.assign({}, info, { role: info.type === 0 ? UserRole.Admin : UserRole.Editor });
        } else {
            const u = await this.fireAuth.currentUser;
            result = Object.assign({}, u, { role: getUserRole() });
        }
        return result;
    }
}
