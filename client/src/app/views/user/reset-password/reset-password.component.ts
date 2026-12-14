import { Component, ViewChild } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { NotificationsService, NotificationType } from 'angular2-notifications';
import { TranslateService } from '@ngx-translate/core';
import { AuthService } from 'src/app/shared/auth_service';

@Component({
    selector: 'app-reset-password',
    templateUrl: './reset-password.component.html',
})
export class ResetPasswordComponent {
    @ViewChild('passwordForm') passwordForm: NgForm;
    account = '';
    nickname = '';
    currentPassword = '';
    password = '';
    passwordAgain = '';
    saving = false;

    // Local data fills the form first; the account query replaces it with the real username and latest nickname.
    constructor(
        private authService: AuthService,
        private router: Router,
        private translate: TranslateService,
        private notifications: NotificationsService
    ) {
        const info = this.authService.getInfo();
        if (info) {
            this.nickname = info.displayName;
        }
        this.loadData();
    }

    private loadData(): void {
        this.authService.getAccount().subscribe((res) => {
            this.account = res.data.username;
            this.nickname = res.data.displayName;
        });
    }

    onSubmit(): void {
        if (!this.saving) {
            if (this.password !== '' && this.password.length < 4) {
                this.showValidationError('qt.failures.password_too_short');
            } else if (!this.passwordForm.valid) {
                this.showValidationError('qt.failures.validation_required');
            } else if (this.password !== this.passwordAgain) {
                this.showValidationError('qt.failures.password_mismatch');
            } else if (this.password !== '' && this.currentPassword === '') {
                this.showValidationError('qt.failures.validation_required');
            } else {
                this.saving = true;
                this.authService.updateAccount({
                    displayName: this.nickname,
                    currentPassword: this.currentPassword,
                    password: this.password,
                    passwordAgain: this.passwordAgain
                }).subscribe(() => {
                    this.saving = false;
                    const key = this.password !== '' ? 'qt.okays.account_updated' : 'qt.okays.nickname_updated';
                    this.notifications.create(this.translate.instant('alert.notification-success'), this.translate.instant(key),
                        NotificationType.Success);
                    if (this.password !== '') {
                        this.authService.clearLocal();
                        this.router.navigate(['/user/login']);
                    } else {
                        // The display name changed, and the top bar only reads it on page load
                        setTimeout(() => { window.location.reload(); }, 1000);
                    }
                }, () => {
                    this.saving = false;
                });
            }
        }
    }

    private showValidationError(key: string): void {
        this.notifications.create(this.translate.instant('alert.notification-error'), this.translate.instant(key),
            NotificationType.Error);
    }
}