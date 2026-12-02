import { Component } from '@angular/core';
import { LoadingService } from 'src/app/shared/loading_service';

@Component({
    selector: 'app-common-loading',
    template: `
        <div class="loading_mask" *ngIf="loading.visible">
            <div class="loading"></div>
        </div>
    `,
    styles: [`
        .loading_mask { position: fixed; top: 0; right: 0; bottom: 0; left: 0; z-index: 2000; display: flex; align-items: center; justify-content: center; background: rgba(0, 0, 0, 0.35); }
        .loading_mask > .loading { position: static; top: auto; left: auto; flex-shrink: 0; }
    `]
})
export class CommonLoadingComponent {
    constructor(public loading: LoadingService) { }
}