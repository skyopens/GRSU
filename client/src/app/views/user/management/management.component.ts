import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { NgForm } from '@angular/forms';
import { TranslateService } from '@ngx-translate/core';
import { BsModalRef, BsModalService } from 'ngx-bootstrap/modal';
import { NotificationsService, NotificationType } from 'angular2-notifications';
import { environment } from 'src/environments/environment';
import { AuthService, INFO_KEY } from 'src/app/shared/auth_service';
import { IUserCreate, IUserItem, IUserUpdate, loadUserApi, UserApi } from 'src/app/apis/user';

@Component({
    selector: 'app-management',
    templateUrl: './management.component.html',
})
export class ManagementComponent implements OnInit {
    @ViewChild('editorTemplate', { static: true }) editorTemplate: TemplateRef<any>;
    @ViewChild('deleteTemplate', { static: true }) deleteTemplate: TemplateRef<any>;

    // This page is visible to super administrators only, each backend endpoint also re-checks permissions independently
    isOwner = false;
    account = '';
    users: IUserItem[] = [];
    dataForm: { id: number; username: string; displayName: string; password: string; } = {
        id: null, username: '', displayName: '', password: ''
    };
    modalRef: BsModalRef;
    deleteTarget: IUserItem = null;
    private api: UserApi;

    constructor(
        private http: HttpClient,
        private auth: AuthService,
        private modalService: BsModalService,
        private notifications: NotificationsService,
        private translate: TranslateService
    ) {
        this.api = loadUserApi(this.http, environment.baseURL);
    }

    ngOnInit(): void {
        const info = this.auth.getInfo();
        this.isOwner = info != null && info.type === 0;
        if (this.isOwner) {
            this.loadAccount();
            this.loadData();
        }
    }

    private loadAccount(): void {
        this.auth.getAccount().subscribe((res) => {
            this.account = res.data.username;
        });
    }

    private loadData(): void {
        this.api.getUsers().subscribe((res) => {
            this.users = res.data;
        });
    }

    // The current user's own row is detected, and its delete button is hidden
    isSelf(item: IUserItem): boolean {
        return item.username === this.account;
    }

    openEditor(item?: IUserItem): void {
        this.dataForm = {
            id: item ? item.id : null,
            username: item ? item.username : '',
            displayName: item ? item.displayName : '',
            password: ''
        };
        this.modalRef = this.modalService.show(this.editorTemplate);
    }

    saveData(form: NgForm): void {
        if (form.valid) {
            if (this.dataForm.id) {
                const data: IUserUpdate = {
                    id: this.dataForm.id,
                    displayName: this.dataForm.displayName,
                    password: this.dataForm.password
                };
                this.api.putUpdate(data).subscribe(() => {
                    this.afterSave();
                });
            } else {
                const data: IUserCreate = {
                    username: this.dataForm.username,
                    displayName: this.dataForm.displayName,
                    password: this.dataForm.password
                };
                this.api.postCreate(data).subscribe(() => {
                    this.afterSave();
                });
            }
        }
    }

    // Refresh the local cache when changing your own nickname, otherwise the header shows a stale name
    private afterSave(): void {
        const self = this.dataForm.username === this.account;
        this.modalRef.hide();
        this.notify();
        if (self) {
            const info = this.auth.getInfo();
            if (info) {
                info.displayName = this.dataForm.displayName;
                localStorage.setItem(INFO_KEY, JSON.stringify(info));
            }
            setTimeout(() => {
                window.location.reload();
            }, 1000);
        } else {
            this.loadData();
        }
    }

    openDelete(item: IUserItem): void {
        this.deleteTarget = item;
        this.modalRef = this.modalService.show(this.deleteTemplate);
    }

    confirmDelete(): void {
        if (this.deleteTarget) {
            this.api.requestDelete({ id: this.deleteTarget.id }).subscribe(() => {
                this.deleteTarget = null;
                this.modalRef.hide();
                this.notify();
                this.loadData();
            });
        }
    }

    private notify(): void {
        this.notifications.create(
            this.translate.instant('alert.notification-success'),
            this.translate.instant('qt.okays.common_desc'),
            NotificationType.Success
        );
    }
}
