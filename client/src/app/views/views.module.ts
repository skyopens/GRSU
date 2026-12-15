import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ViewRoutingModule } from './views.routing';
import { SharedModule } from '../shared/shared_module';

import { BrowserAnimationsModule } from '@angular/platform-browser/animations';
import { HeadroomModule } from '@ctrl/ngx-headroom';
import { HomeComponent } from './home/home.component';
import { ScrollToModule } from '@nicky-lenaers/ngx-scroll-to';
@NgModule({
    declarations: [HomeComponent],
    imports: [
        CommonModule,
        ViewRoutingModule,
        SharedModule,
        BrowserAnimationsModule,
        HeadroomModule,
        ScrollToModule.forRoot(),
    ],
})
export class ViewsModule { }