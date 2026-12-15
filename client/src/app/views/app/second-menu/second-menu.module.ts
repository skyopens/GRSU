import { NgModule } from '@angular/core';
import { RoleComponent } from './role/role.component';
import { ModeComponent } from './mode/mode.component';
import { SecondMenuComponent } from './second-menu.component';
import { SecondMenuRoutingModule } from './second-menu.routing';
import { SharedModule } from 'src/app/shared/shared_module';
import { LayoutContainersModule } from 'src/app/containers/layout/layout.containers.module';
import { AccordionModule } from 'ngx-bootstrap/accordion';

@NgModule({
    declarations: [SecondMenuComponent, RoleComponent, ModeComponent],
    imports: [
        SharedModule,
        LayoutContainersModule,
        SecondMenuRoutingModule,
        AccordionModule.forRoot()
    ]
})
export class SecondMenuModule { }
