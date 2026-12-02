import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class LoadingService {
    private pending = 0;
    visible = false;

    start(): void {
        this.pending += 1;
        if (this.pending === 1) {
            this.visible = true;
        }
    }

    stop(): void {
        if (this.pending > 0) {
            this.pending -= 1;
            if (this.pending === 0) {
                this.visible = false;
            }
        }
    }
}