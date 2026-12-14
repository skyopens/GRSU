import { Directive, Input, TemplateRef, ViewContainerRef } from '@angular/core';
import { AuthService } from './auth_service';

// Shows the block only when the account has the given permission
@Directive({ selector: '[appPermission]' })
export class PermissionDirective {
    @Input() set appPermission(level: string) {
        const info = this.auth.getInfo();
        let visible = false;
        if (this.auth.getToken() != null && info != null) {
            if (level === 'delete') {
                visible = info.type === 0;
            } else if (level === 'edit') {
                visible = info.type === 0 || info.type === 1;
            }
        }
        this.view.clear();
        if (visible) {
            this.view.createEmbeddedView(this.template);
        }
    }

    constructor(
        private template: TemplateRef<any>,
        private view: ViewContainerRef,
        private auth: AuthService
    ) {
    }
}