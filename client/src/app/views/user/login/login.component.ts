import { Component, ViewChild } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from 'src/app/shared/auth_service';
import { environment } from 'src/environments/environment';

@Component({
    selector: 'app-login',
    templateUrl: './login.component.html'
})
export class LoginComponent {
    @ViewChild('loginForm') loginForm: NgForm;
    usernameModel = '';
    passwordModel = '';

    buttonDisabled = false;
    buttonState = '';

    constructor(private authService: AuthService, private router: Router) { }

    onSubmit(): void {
        if (this.loginForm.valid && !this.buttonDisabled) {
            this.buttonDisabled = true;
            this.buttonState = 'show-spinner';
            // The backend checks the credentials; on success the token is stored and the portal opens.
            this.authService.login({ username: this.usernameModel, password: this.passwordModel }).subscribe(() => {
                this.router.navigate([environment.adminRoot]);
            }, () => {
                this.buttonDisabled = false;
                this.buttonState = '';
            });
        }
    }

    // Guest entry: opens the portal home without a session.
    guest(): void {
        this.router.navigate([environment.adminRoot + '/vien']);
    }
}
