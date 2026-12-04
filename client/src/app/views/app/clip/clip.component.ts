import { Component, OnDestroy, TemplateRef, ViewChild } from '@angular/core';
import { NgForm } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { TranslateService } from '@ngx-translate/core';
import { BsModalRef, BsModalService } from 'ngx-bootstrap/modal';
import { Subscription } from 'rxjs';
import { take } from 'rxjs/operators';
import { NotificationsService, NotificationType } from 'angular2-notifications';
import { ClipService } from 'src/app/data/clip_service';
import { IClip, IClipSaveData } from 'src/app/apis/clip';
import { AuthService } from 'src/app/shared/auth_service';

@Component({
    selector: 'app-clip-menu',
    templateUrl: './clip.component.html',
    styles: [`
        app-player { display: block; width: 100%; }
        .btn_search > i { display: inline-block; transform: scale(1.3); }
        .introduce_box { padding: 1.1rem 1.7rem; }
        .video_box ::ng-deep .video-js {
            width: 100%;
            height: auto;
            .vjs-tech { position: relative; }
            .vjs-controls-enabled.vjs-v7 {
                height: auto;
                width: auto;
                padding-top: 0;
            }
        }
        .clip_pic { width: 100%; height: 170px; object-fit: cover; }
        .language_group { padding: 15px 0; border-bottom: 1px solid #d7d7d7; }
        .clip_embed { position: relative; width: 100%; padding-top: 56.25%; }
        .clip_embed iframe { position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: 0; }
    `]
})
export class ClipComponent implements OnDestroy {
    @ViewChild('videoTpl', { static: true }) videoTpl: TemplateRef<any>;

    // The search matches the title in the current language only
    clips: IClip[] = [];
    categories = ['beginner', 'intermediate', 'advanced', 'other'];
    category = '';
    searchKey = '';
    lang = 'zh_CN';
    isAdmin = false;
    private langSub: Subscription;

    // mp4 goes through video.js, platform videos go through an iframe
    playerOptions = {};
    embedSrc: SafeResourceUrl = null;
    current: IClip = {} as IClip;
    modalRef: BsModalRef;
    deleteTarget: IClip = null;

    constructor(
        private modalService: BsModalService,
        private sanitizer: DomSanitizer,
        private translate: TranslateService,
        private clip: ClipService,
        private auth: AuthService,
        private notifications: NotificationsService
    ) {
        const info = this.auth.getInfo();
        this.isAdmin = this.auth.getToken() != null && info != null && info.type === 0;
        this.lang = this.translate.currentLang;
        this.langSub = this.translate.onLangChange.subscribe((ev) => {
            this.lang = ev.lang;
        });
        this.loadClips();
    }

    // Reload after the category changes, an empty string stands for all categories
    handleChangeCategory(key: string): void {
        this.category = key;
        this.loadClips();
    }

    handleSearch(): void {
        this.loadClips();
    }

    // Only selected category
    activeClass(key: string): string {
        return this.category === key ? 'btn-primary' : 'btn-outline-primary';
    }

    private loadClips(): void {
        this.clip.getClips({ category: this.category, search: this.searchKey, lang: this.lang })
            .subscribe((clips) => {
                this.clips = clips;
            });
    }

    // When switching languages, the list data remains unchanged; trackBy lets Angular reuse the existing cards.
    trackById(index: number, item: IClip): number {
        return item.id;
    }

    openModal(item: IClip): void {
        this.current = item;
        this.deleteTarget = null;
        // A plain string is rejected by Angular
        this.embedSrc = this.sanitizer.bypassSecurityTrustResourceUrl(this.buildEmbedSrc(item));
        this.playerOptions = {};
        if (item.platform === 'mp4') {
            this.playerOptions = {
                preload: 'auto',
                controls: true,
                autoplay: true,
                fluid: true,
                poster: item.poster,
                sources: [{ src: item.src, type: 'video/mp4' }]
            };
        }
        this.modalRef = this.modalService.show(this.videoTpl, { class: 'modal-lg' });
    }

    // Turn the page link into the embed address each platform player expects
    buildEmbedSrc(item: IClip): string {
        let result = '';
        const youtube = /(v=|youtu\.be\/|embed\/)([\w-]{11})/.exec(item.src);
        const bilibili = /(BV[0-9A-Za-z]{10})/.exec(item.src);
        if (item.platform === 'youtube' && youtube) {
            result = `https://www.youtube.com/embed/${youtube[2]}?autoplay=1&rel=0`;
        }
        if (item.platform === 'bilibili' && bilibili) {
            result = `https://player.bilibili.com/player.html?bvid=${bilibili[1]}&autoplay=1&danmaku=0&high_quality=1`;
        }
        return result;
    }

    closeModal(): void {
        if (this.modalRef) {
            this.modalRef.hide();
        }
    }

    @ViewChild('editorTemplate', { static: false }) editorTemplate: TemplateRef<any>;
    editorModal: BsModalRef;
    dataForm: IClipSaveData = {} as IClipSaveData;
    languages = [{
        key: 'zh_CN', label: '中文'
    }, {
        key: 'en_US', label: 'English'
    }, {
        key: 'ru_RU', label: 'Русский'
    }, {
        key: 'be_BY', label: 'Беларуская'
    }];
    platforms = ['youtube', 'bilibili'];
    editorConfig = { backdrop: true, class: 'modal-right' };

    openEditor(item?: IClip): void {
        this.resetForm();
        if (item) {
            Object.assign(this.dataForm, {
                id: item.id,
                category: item.category,
                title: Object.assign({}, item.title),
                desc: Object.assign({}, item.desc),
                platform: item.platform,
                src: item.src,
                poster: item.poster
            });
        }
        if (item && this.modalRef) {
            // Wait for the player modal to close so two backdrops do not stack up.
            this.modalService.onHidden.pipe(take(1)).subscribe(() => {
                this.editorModal = this.modalService.show(this.editorTemplate, this.editorConfig);
            });
            this.modalRef.hide();
        } else {
            this.editorModal = this.modalService.show(this.editorTemplate, this.editorConfig);
        }
    }

    private resetForm(): void {
        this.dataForm = {
            category: this.category || 'beginner',
            title: { zh_CN: '', en_US: '', ru_RU: '', be_BY: '' },
            desc: { zh_CN: '', en_US: '', ru_RU: '', be_BY: '' },
            platform: 'youtube',
            src: '',
            poster: ''
        };
    }

    saveData(form: NgForm): void {
        if (form.valid) {
            const payload = Object.assign({}, this.dataForm);
            const request = payload.id ? this.clip.updateClip(payload) : this.clip.createClip(payload);
            request.subscribe(() => {
                this.editorModal.hide();
                this.notify('qt.branch.clip.save_success');
                this.loadClips();
            });
        }
    }

    openDelete(item: IClip): void {
        this.deleteTarget = item;
    }

    cancelDelete(): void {
        this.deleteTarget = null;
    }

    confirmDelete(): void {
        if (this.deleteTarget && this.deleteTarget.id) {
            this.clip.deleteClip({ id: this.deleteTarget.id }).subscribe(() => {
                this.deleteTarget = null;
                this.modalRef.hide();
                this.notify('qt.branch.clip.delete_success');
                this.loadClips();
            });
        }
    }

    private notify(message: string): void {
        this.notifications.create(
            this.translate.instant('alert.success'),
            this.translate.instant(message),
            NotificationType.Success,
            { theClass: 'outline', timeOut: 3000, showProgressBar: false }
        );
    }

    ngOnDestroy(): void {
        this.langSub.unsubscribe();
    }
}