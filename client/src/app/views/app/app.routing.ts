import { NgModule } from '@angular/core';
import { Routes, RouterModule } from '@angular/router';
import { AppComponent } from './app.component';
import { BlankPageComponent } from './blank-page/blank-page.component';
import { VienComponent } from './vien/vien.component';
import { AccountComponent } from '../user/account/account.component';
import { ManagementComponent } from '../user/management/management.component';
import { MemoryComponent } from './memory/memory.component';

const routes: Routes = [{
    path: '', component: AppComponent,
    children: [{
        path: '', pathMatch: 'full', redirectTo: 'vien'
    }, {
        path: 'vien', component: VienComponent
    }, {
        path: 'second-menu', loadChildren: () => import('./second-menu/second-menu.module').then(m => m.SecondMenuModule)
    }, {
        path: 'store', loadChildren: () => import('./store/store.module').then(m => m.StoreModule)
    }, {
        path: 'clip', loadChildren: () => import('./clip/clip.module').then(m => m.ClipModule)
    }, {
        path: 'memory', component: MemoryComponent
    }, {
        path: 'reset-password', component: AccountComponent
    }, {
        path: 'users', component: ManagementComponent
    }, {
        path: 'blank-page', component: BlankPageComponent
    }]
}];

@NgModule({
    imports: [RouterModule.forChild(routes)],
    exports: [RouterModule]
})
export class AppRoutingModule {}