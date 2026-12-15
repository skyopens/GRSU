import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { BlankPageComponent } from './blank-page/blank-page.component';
import { BsDropdownModule } from 'ngx-bootstrap/dropdown';
import { CollapseModule } from 'ngx-bootstrap/collapse';
import { VienComponent } from './vien/vien.component';
import { AppComponent } from './app.component';
import { AppRoutingModule } from './app.routing';
import { SharedModule } from 'src/app/shared/shared_module';
import { LayoutContainersModule } from 'src/app/containers/layout/layout.containers.module';
import { FormsModule } from '@angular/forms';
import { AccountComponent } from '../user/account/account.component';
import { ManagementComponent } from '../user/management/management.component';
import { MemoryComponent } from './memory/memory.component';

@NgModule({
    declarations: [
        BlankPageComponent,
        VienComponent,
        AccountComponent,
        ManagementComponent,
        MemoryComponent,
        AppComponent
    ],
    imports: [
        CommonModule,
        FormsModule,
        AppRoutingModule,
        SharedModule,
        LayoutContainersModule,
        BsDropdownModule.forRoot(),
        CollapseModule.forRoot()
    ]
})
export class AppModule {}