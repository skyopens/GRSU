import { Component, OnInit, OnDestroy, HostListener } from '@angular/core';
import { Subscription } from 'rxjs';
import { SidebarService, ISidebar } from '../sidebar/sidebar.service';
import { LangService, Language } from 'src/app/shared/lang_service';
import { AuthService } from 'src/app/shared/auth_service';
import { getThemeColor, setThemeColor } from 'src/app/utils/util';
import { environment } from 'src/environments/environment';

@Component({
    selector: 'app-topnav',
    templateUrl: './topnav.component.html',
})
export class TopnavComponent implements OnInit, OnDestroy {
    sidebar: ISidebar;
    subscription: Subscription;
    userName = '';
    isLoggedIn = false;
    accountUrl = `${environment.adminRoot}/reset-password`;
    usersUrl = `${environment.adminRoot}/users`;
    isOwner = false;
    languages: Language[];
    currentLanguage: string;
    isSingleLang;
    isFullScreen = false;
    isDarkModeActive = false;

    constructor(
        private sidebarService: SidebarService,
        private authService: AuthService,
        private langService: LangService
    ) {
        this.languages = this.langService.supportedLanguages;
        this.currentLanguage = this.langService.languageShorthand;
        this.isSingleLang = this.langService.isSingleLang;
        this.isDarkModeActive = getThemeColor().indexOf('dark') > -1 ? true : false;
    }

    onDarkModeChange(event): void {
        let color = getThemeColor();
        if (color.indexOf('dark') > -1) {
            color = color.replace('dark', 'light');
        } else if (color.indexOf('light') > -1) {
            color = color.replace('light', 'dark');
        }
        setThemeColor(color);
        setTimeout(() => {
            window.location.reload();
        }, 200);
    }

    fullScreenClick(): void {
        if (document.fullscreenElement) {
            document.exitFullscreen();
        } else {
            document.documentElement.requestFullscreen();
        }
    }

    @HostListener('document:fullscreenchange', ['$event'])
    handleFullscreen(event): void {
        if (document.fullscreenElement) {
            this.isFullScreen = true;
        } else {
            this.isFullScreen = false;
        }
    }

    onLanguageChange(lang): void {
        this.langService.language = lang.code;
        this.currentLanguage = this.langService.languageShorthand;
    }

    ngOnInit(): void {
        // Topnav login state: show the account name when a local session exists, otherwise the Login link.
        this.isLoggedIn = this.authService.isLoggedIn();
        const info = this.authService.getInfo();
        if (this.isLoggedIn && info) {
            this.userName = info.displayName || 'Admin';
            this.isOwner = info.type === 0; // Only super admin can see the User Management entry
        }
        this.subscription = this.sidebarService.getSidebar().subscribe(
            (res) => {
                this.sidebar = res;
            },
            (err) => {
                console.error(`An error occurred: ${err.message}`);
            }
        );
    }

    ngOnDestroy(): void {
        this.subscription.unsubscribe();
    }

    menuButtonClick = (e: { stopPropagation: () => void }, menuClickCount: number, containerClassnames: string) => {
        if (e) {
            e.stopPropagation();
        }

        setTimeout(() => {
            const event = document.createEvent('HTMLEvents');
            event.initEvent('resize', false, false);
            window.dispatchEvent(event);
        }, 350);

        this.sidebarService.setContainerClassnames(
            ++menuClickCount,
            containerClassnames,
            this.sidebar.selectedMenuHasSubItems
        );
    }

    mobileMenuButtonClick = (
        event: { stopPropagation: () => void },
        containerClassnames: string
    ) => {
        if (event) {
            event.stopPropagation();
        }
        this.sidebarService.clickOnMobileMenu(containerClassnames);
    }

    onSignOut(): void {
        this.authService.logout().subscribe(() => {
            window.location.reload();
        });
    }
}