import { Component, ViewChild } from '@angular/core';
import { NgForm } from '@angular/forms';
import { NotificationsService, NotificationType } from 'angular2-notifications';
import { AuthService } from 'src/app/shared/auth_service';

@Component({
    selector: 'app-forgot-password',
    templateUrl: './forgot-password.component.html',
})
export class ForgotPasswordComponent {
    @ViewChild('passwordForm') passwordForm: NgForm;
    buttonDisabled = false;
    buttonState = '';

    constructor(private authService: AuthService, private notifications: NotificationsService) { }



    onSubmit(): void {
        if (this.passwordForm.valid && !this.buttonDisabled) {
            this.buttonDisabled = true;
            this.buttonState = 'show-spinner';

            this.authService.sendPasswordEmail(this.passwordForm.value.email).then(() => {
                this.notifications.create('Done', 'Password reset email is sent.', NotificationType.Bare);
                this.buttonDisabled = false;
                this.buttonState = '';

            }).catch((error) => {
                this.notifications.create('Error', error.message, NotificationType.Bare);
                this.buttonDisabled = false;
                this.buttonState = '';
            });
        }
    }

}