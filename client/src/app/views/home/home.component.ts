import {
    Component,
    OnInit,
    Renderer2,
    OnDestroy,
    HostListener,
    ElementRef,
} from '@angular/core';
import { ScrollToService, ScrollToConfigOptions } from '@nicky-lenaers/ngx-scroll-to';
import { environment } from 'src/environments/environment';
import { Router } from '@angular/router';

@Component({
    selector: 'app-home',
    templateUrl: './home.component.html'
})
export class HomeComponent implements OnInit, OnDestroy {
    constructor(private renderer: Renderer2, private elRef: ElementRef, private scrollToService: ScrollToService, private router: Router) { }

    showMobileMenu = false;

    buyUrl = environment.buyUrl;
    adminRoot = environment.adminRoot;

    ngOnInit(): void {
        if (window.location.pathname === '/') {
            this.router.navigateByUrl('/app/vien', { replaceUrl: true });
        }
        this.renderer.addClass(document.body, 'no-footer');
    }
    ngOnDestroy(): void {
        this.renderer.removeClass(document.body, 'no-footer');
    }

    @HostListener('window:resize', ['$event'])
    onResize(event): void {
        const homeRect = this.elRef.nativeElement
            .querySelector('.home-row')
            .getBoundingClientRect();

        const homeSection = this.elRef.nativeElement.querySelector(
            '.landing-page .section.home'
        );
        homeSection.style.backgroundPositionX = homeRect.x - 580 + 'px';

        if (event.target.innerWidth >= 992) {
            this.renderer.removeClass(
                this.elRef.nativeElement.querySelector('.landing-page'),
                'show-mobile-menu'
            );
        }
    }

    @HostListener('window:click', ['$event'])
    onClick(event): void {
        this.showMobileMenu = false;
    }

    @HostListener('window:scroll', ['$event'])
    onScroll(event): void {
        this.showMobileMenu = false;
    }

    scrollTo(target): void {
        const config: ScrollToConfigOptions = {
            target,
            offset: -150
        };

        this.scrollToService.scrollTo(config);
    }
}