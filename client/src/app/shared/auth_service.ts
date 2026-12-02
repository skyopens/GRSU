import { Injectable } from '@angular/core';
import { AngularFireAuth } from '@angular/fire/auth';
import { from, Observable, of } from 'rxjs';
import { catchError, finalize, map } from 'rxjs/operators';
import { HttpClient } from '@angular/common/http';
import { environment } from 'src/environments/environment';
import { getUserRole } from 'src/app/utils/util';
import { UserRole } from './auth_roles';
import { loadAuthApi, IAuthInfo } from '../apis/auth';

// 登录凭据类型：登录接口的请求体
// Credential types for the login endpoint body.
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

// localStorage 的 key 固定写死在这里，不放进 environment
// localStorage keys are fixed here on purpose, not added to environment.
export const TOKEN_KEY = 'auth_token';
export const INFO_KEY = 'auth_info';

@Injectable({ providedIn: 'root' })
export class AuthService {
    auth: ReturnType<typeof loadAuthApi>;

    constructor(private fireAuth: AngularFireAuth, private http: HttpClient) {
        this.auth = loadAuthApi(this.http, environment.baseURL);
    }

    // ===== 后端 token 登录 =====
    // ===== Backend token login =====

    // 管理员登录：成功后把 token 与账户信息存进 localStorage
    // Admin login: stores the token and account info in localStorage on success.
    login(credentials: ISignInCredentials): Observable<IAuthInfo> {
        const result = this.auth.login({ username: credentials.username, password: credentials.password }).pipe(
            map((resp) => {
                localStorage.setItem(TOKEN_KEY, resp.data.token);
                localStorage.setItem(INFO_KEY, JSON.stringify(resp.data));
                return resp.data;
            })
        );
        return result;
    }

    // 当前保存的 token；未登录时为 null
    // The stored token, or null when not logged in.
    getToken(): string {
        const result = localStorage.getItem(TOKEN_KEY);
        return result;
    }

    // 登录的账户信息；未登录时为 null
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

    // 是否已登录（guard 用：本地有 token 即放行，过期交给 401 处理）
    // Whether a session is stored; the guard trusts the local token and lets 401 handle expiry.
    isLoggedIn(): boolean {
        const result = this.getToken() != null;
        return result;
    }

    // 登出：调后端删会话，无论成败都清掉本地存储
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

    // 登出时调用：只清本地，不请求后端；401 由拦截器自己清理，不走这里
    // Called on logout: clears the local session without a backend call; the interceptor clears 401 itself.
    clearLocal(): void {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(INFO_KEY);
    }

    // ===== 以下为模板自带 Firebase 登录，页面已不再调用，保留待后续清理 =====
    // ===== Firebase login below ships with the template; pages no longer call it. =====

    // tslint:disable-next-line:typedef
    firebaseSignIn(credentials: { email: string; password: string; }) {
        return this.fireAuth
            .signInWithEmailAndPassword(credentials.email, credentials.password)
            .then(({ user }) => {
                return user;
            });
    }

    // tslint:disable-next-line:typedef
    firebaseSignOut() {
        return from(this.fireAuth.signOut());
    }

    // tslint:disable-next-line:typedef
    register(credentials: ICreateCredentials) {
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

    // tslint:disable-next-line:typedef
    sendPasswordEmail(email) {
        return this.fireAuth.sendPasswordResetEmail(email).then(() => {
            return true;
        });
    }

    // tslint:disable-next-line:typedef
    resetPassword(credentials: IPasswordReset) {
        return this.fireAuth
            .confirmPasswordReset(credentials.code, credentials.newPassword)
            .then((data) => {
                return data;
            });
    }

    // 兼容旧调用方（sidebar 菜单过滤 / topnav）：本地有 token 会话时按 type 映射成模板角色，
    // 否则回退到 Firebase 用户；始终返回带 role 的对象，保证未登录访客的菜单过滤不崩
    // Compatibility for old callers: a stored token session maps its type to the template role,
    // otherwise falls back to the Firebase user; always returns an object with a role.
    // tslint:disable-next-line:typedef
    async getUser() {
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
