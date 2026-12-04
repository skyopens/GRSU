import { Injectable } from '@angular/core';
import { HttpInterceptor, HttpRequest, HttpHandler, HttpEvent, HttpResponse, HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { TranslateService } from '@ngx-translate/core';
import { NotificationsService, NotificationType } from 'angular2-notifications';
import { Observable, throwError } from 'rxjs';
import { map, catchError, finalize } from 'rxjs/operators';
import { LoadingService } from 'src/app/shared/loading_service';
import { INFO_KEY, TOKEN_KEY } from 'src/app/shared/auth_service';

@Injectable()
export class ApiInterceptor implements HttpInterceptor {

    constructor(
        private loading: LoadingService,
        private translate: TranslateService,
        private notifications: NotificationsService,
        private router: Router
    ) { }

    intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
        // 1. request hook
        const handledReq = this.handleRequest(req);
        this.loading.start();

        return next.handle(handledReq).pipe(
            // 2. response hook
            map((ev: HttpEvent<any>) => {
                if (ev instanceof HttpResponse) {
                    const httpStatus = ev.status;
                    const body = ev.body;
                    const respStat = body && body.status;
                    const isSuccess = respStat === 'OKAY' || respStat === 'PAGE_OUT_OF_RANGE';

                    if ((httpStatus !== 200 && httpStatus !== 201) || !isSuccess) {
                        throw new HttpErrorResponse({
                            error: body,
                            headers: ev.headers,
                            status: httpStatus,
                            statusText: 'Request failed',
                            url: ev.url || undefined
                        });
                    } else {
                        return ev;
                    }

                }

                return ev;
            }),

            // 3. response error 钩子：真正的 4xx/5xx 也统一处理
            catchError((error: any) => {
                const handledError = this.handleResponseError(error);
                if (handledError.status === 401) {
                    this.handleSessionExpired(req);
                }
                this.notifyError(handledError);
                return throwError(handledError); // 统一提示归拦截器管，但错误要继续往下传，页面想处理仍然能拿到
            }),
            finalize(() => {
                this.loading.stop();
            })
        );
    }

    private handleRequest(req: HttpRequest<any>): HttpRequest<any> {
        let body = req.body;

        // 这里只是示例：请求前做一些统一小处理
        if (body && typeof body === 'object' && !(body instanceof FormData)) {
            // body = {
            //     ...body,
            //     _ts: Date.now()
            // };

            // 例如把空字符串去掉前后空格
            Object.keys(body).forEach(key => {
                if (typeof body[key] === 'string') {
                    body[key] = body[key].trim();
                }
            });
        }

        // Attach the session token when it is logined; public requests stay untouched.
        const token = localStorage.getItem(TOKEN_KEY);
        const headers: { [name: string]: string } = { Accept: 'application/json' };
        if (token) {
            headers.Authorization = 'Bearer ' + token;
        }

        return req.clone({
            body,
            setHeaders: headers
        });
    }

    private handleResponseError(error: any): HttpErrorResponse {
        if (error instanceof HttpErrorResponse) {
            return error;
        }

        return new HttpErrorResponse({
            error,
            status: 500,
            statusText: 'Unknown Error'
        });
    }

    private notifyError(error: any): void {
        this.notifications.create(
            this.translate.instant('alert.error_title'),
            this.errorMessage(error),
            NotificationType.Error,
            { theClass: 'outline', timeOut: 4000, showProgressBar: false }
        );
    }

    // 后端 data 是字符串，取出后翻成当前语言
    private errorMessage(error: any): string {
        const data = error && error.error ? error.error.data : null;
        let result = '';

        if (typeof data === 'string') {
            result = this.failureText(data);
        }

        if (result === '') {
            result = this.translate.instant('alert.error_request');
        }
        return result;
    }

    // 普通文字原样返回，qt.failures 的键才翻译
    private failureText(text: string): string {
        let result = text;
        if (text.indexOf('qt.failures.') > -1) {
            result = this.translate.instant(text);
        }
        return result;
    }

    // 401: the session is gone; clear it and go back to the login page so the topnav, the sidebar and the page never keep a stale login state.
    private handleSessionExpired(req: HttpRequest<any>): void {
        if (req.url.indexOf('/apis/auth/login') < 0) {
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(INFO_KEY);
            if (this.router.url.indexOf('/user/login') < 0) {
                this.router.navigate(['/user/login']);
            }
        }
    }
}