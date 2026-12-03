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
                return throwError(() => handledError);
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
        const detail = this.backendMessage(error);
        let message = this.translate.instant('alert.error_request');
        if (detail !== '') {
            message = this.translate.instant('alert.error_detail', { message: detail });
        }
        this.notifications.create(
            this.translate.instant('alert.error_title'),
            message,
            NotificationType.Error,
            { theClass: 'outline', timeOut: 4000, showProgressBar: false }
        );
    }

    // The envelope data from backend is either a string or a { field: reason } map from validation; flatten both to one line.
    // Only 4xx/5xx carry a message: PAGE_OUT_OF_RANGE comes back as HTTP 200 with an encrypted page in data.
    private backendMessage(error: any): string {
        let result = '';
        const data = error && error.error ? error.error.data : null;
        const isHttpError = error && typeof error.status === 'number' && error.status >= 400;
        if (isHttpError) {
            if (typeof data === 'string') {
                result = data;
            } else if (data && typeof data === 'object') {
                const messages: string[] = [];
                for (const key of Object.keys(data)) {
                    messages.push(data[key]);
                }
                result = messages.join('; ');
            }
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