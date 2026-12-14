import { AfterViewInit, Component, ElementRef, HostListener, OnDestroy, ViewChild } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { NgForm } from '@angular/forms';
import { TranslateService } from '@ngx-translate/core';
import { NotificationsService, NotificationType } from 'angular2-notifications';
import { environment } from 'src/environments/environment';
import { IMemory, IMemoryCard, loadMemoryApi, MemoryApi } from 'src/app/apis/memory';

@Component({
    selector: 'app-memory-wall',
    templateUrl: './memory.component.html',
    styles: [`
        .memory_wall { position: relative; }
        .memory_card { position: absolute; width: 240px; height: 150px; padding: 12px; overflow: hidden; cursor: move; user-select: none; }
        .memory_card_open { width: 420px; height: 320px; padding: 20px; overflow-y: auto; cursor: auto; user-select: text; }
        .memory_card_anim { transition: left 0.4s linear, top 0.4s linear, width 0.4s linear, height 0.4s linear; }
        .memory_overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0, 0, 0, 0.45); z-index: 2000; }
        .memory_nickname { margin-bottom: 6px; font-weight: 600; color: #e07b39; }
        .memory_content { margin-bottom: 6px; font-size: 13px; line-height: 1.5; max-height: 60px; overflow: hidden; word-break: break-all; }
        .memory_card_open .memory_content { max-height: none; overflow: visible; }
        .memory_date { position: absolute; left: 12px; bottom: 10px; font-size: 12px; margin: 0; color: #9a9a9a; }
        .memory_actions { position: absolute; right: 8px; bottom: 8px; }
    `]
})
export class MemoryComponent implements AfterViewInit, OnDestroy {
    // Main data: the list, the form, and add or remove
    memories: IMemoryCard[] = [];
    draft: { nickname: string; content: string; } = { nickname: '', content: '' };
    private api: MemoryApi;

    constructor(
        private http: HttpClient,
        private translate: TranslateService,
        private notifications: NotificationsService
    ) {
        this.api = loadMemoryApi(this.http, environment.baseURL);
    }

    loadData(): void {
        this.api.getMemories().subscribe((res) => {
            const list: IMemoryCard[] = [];
            for (let i = 0; i < res.data.length; i++) {
                const item: IMemory = res.data[i];
                const entry: IMemoryCard = {
                    id: item.id, nickname: item.nickname, content: item.content, createdAt: item.createdAt,
                    left: 0, top: 0, z: 0, open: false, anim: false
                };
                list.push(entry);
            }
            this.memories = list;
            this.current = null;
            this.layout();
        });
    }

    submit(form: NgForm): void {
        if (form.valid) {
            this.api.postCreate({ nickname: this.draft.nickname, content: this.draft.content }).subscribe(() => {
                form.resetForm();
                this.draft.nickname = '';
                this.draft.content = '';
                this.notify();
                this.loadData();
            });
        }
    }

    remove(item: IMemoryCard, ev: Event): void {
        ev.stopPropagation();
        if (window.confirm(this.translate.instant('qt.branch.memory.delete_confirm'))) {
            this.api.requestDelete({ id: item.id }).subscribe(() => {
                this.notify();
                this.loadData();
            });
        }
    }

    private notify(): void {
        this.notifications.create(
            this.translate.instant('alert.notification-success'),
            this.translate.instant('qt.okays.common_desc'),
            NotificationType.Success
        );
    }

    // The wall and the layout: measure once, then place the cards on a grid
    @ViewChild('wall', { static: true }) wall: ElementRef;
    wallSize = { width: 0, height: 0 };

    // Both card sizes, kept the same as the width and height in the styles
    private card = { width: 240, height: 150 };
    private big = { width: 420, height: 320 };
    // The zoomed card is 320 tall, plus 40 of room, so the wall never goes below this
    private minWallHeight = 360;
    // The gap between two cards in the same column
    private stepY = 128;
    // How low a card may go, the wall height plus forty percent
    private maxTop = 0;
    private maxZ = 1;

    ngAfterViewInit(): void {
        // Measure the wall once on entry; rect.top is already viewport based, so do not add the scroll offset
        const rect = this.wall.nativeElement.getBoundingClientRect();
        const available = document.documentElement.clientHeight - rect.top - 40;
        let height: number = 0;
        if (available < this.minWallHeight) {
            height = this.minWallHeight;
        } else {
            height = available;
        }
        this.wallSize.width = rect.width;
        this.wallSize.height = height;
        this.maxTop = Math.round(this.wallSize.height * 1.4 - this.card.height);
        // Set the height directly instead of binding it, so the write cannot land after change detection
        this.wall.nativeElement.style.height = height + 'px';
        document.addEventListener('touchmove', this.blockScroll, { passive: false });
        this.loadData();
    }

    ngOnDestroy(): void {
        // The listener outlives the component and would block scrolling elsewhere
        document.removeEventListener('touchmove', this.blockScroll);
    }

    // Cards sit on a grid first, the small random offset makes them look scattered
    private layout(): void {
        // Count the rows that fit, then the columns the cards need, squeeze the gap if needed
        const maxRows = this.countMaxRows();
        const need = Math.ceil(this.memories.length / maxRows);
        let columns: number = 0;
        if (need < 1) {
            columns = 1;
        } else {
            columns = need;
        }

        let stepX = 180;
        if (columns > 1) {
            const fit = Math.round((this.wallSize.width - this.card.width) / (columns - 1));
            if (fit < stepX) {
                stepX = fit;
            }
        }

        const usedWidth = (columns - 1) * stepX + this.card.width;
        const freeWidth = this.wallSize.width - usedWidth;
        let offsetX: number = 0;
        if (freeWidth < 0) {
            offsetX = 0;
        } else {
            offsetX = Math.round(freeWidth / 2);
        }

        for (let i = 0; i < this.memories.length; i++) {
            const item = this.memories[i];
            const col = i % columns;
            const row = Math.floor(i / columns);
            item.left = offsetX + col * stepX + this.randomOffset();
            item.top = 20 + row * this.stepY + this.randomOffset();
            item.z = i + 1;
            item.open = false;
            item.anim = false;
            this.keepInside(item);
        }
        this.maxZ = this.memories.length + 1;
    }

    // Count the rows that fit in the wall starting from 20, at least one row
    private countMaxRows(): number {
        const usable = this.maxTop - 20;
        const rows = Math.floor(usable / this.stepY) + 1;
        let result: number = 0;
        if (rows < 1) {
            result = 1;
        } else {
            result = rows;
        }
        return result;
    }

    private randomOffset(): number {
        return Math.round(Math.random() * 36 - 18);
    }

    // Left, right and top stay inside the wall, the bottom may go below it up to maxTop
    private keepInside(item: IMemoryCard): void {
        if (item.left < 0) {
            item.left = 0;
        }
        if (item.top < 0) {
            item.top = 0;
        }
        if (item.left > this.wallSize.width - this.card.width) {
            item.left = this.wallSize.width - this.card.width;
        }
        if (item.top > this.maxTop) {
            item.top = this.maxTop;
        }
    }

    private drag = { item: null, startX: 0, startY: 0, startLeft: 0, startTop: 0, moved: false };
    // A finger has to rest this long first, a quick swipe still scrolls the page
    private press = { delay: 180, timer: null, ready: false };

    // Only a listener added by hand can preventDefault here, the one Angular adds is passive
    private blockScroll = (ev: TouchEvent): void => {
        if (this.press.ready) {
            ev.preventDefault();
        }
    };

    startDrag(item: IMemoryCard, ev: PointerEvent): void {
        if (!item.open) {
            // Measure again the width before dragging, the sidebar or the window may have changed
            this.wallSize.width = this.wall.nativeElement.clientWidth;
            this.drag.item = item;
            this.drag.startX = ev.clientX;
            this.drag.startY = ev.clientY;
            this.drag.startLeft = item.left;
            this.drag.startTop = item.top;
            this.drag.moved = false;
            this.maxZ = this.maxZ + 1;
            item.z = this.maxZ;
            if (ev.pointerType === 'touch') {
                // A finger has to rest a while first, otherwise scrolling the page drags the card
                this.press.ready = false;
                this.press.timer = setTimeout(() => {
                    this.press.ready = true;
                }, this.press.delay);
            } else {
                this.press.ready = true;
            }
        }
    }

    @HostListener('document:pointermove', ['$event'])
    handleMove(ev: PointerEvent): void {
        if (this.drag.item) {
            // Only a move over eight pixels counts as a drag
            if (Math.abs(ev.clientX - this.drag.startX) > 8) {
                this.drag.moved = true;
            }
            if (Math.abs(ev.clientY - this.drag.startY) > 8) {
                this.drag.moved = true;
            }
            if (this.press.ready) {
                this.drag.item.left = this.drag.startLeft + ev.clientX - this.drag.startX;
                this.drag.item.top = this.drag.startTop + ev.clientY - this.drag.startY;
                this.keepInside(this.drag.item);
            } else if (this.drag.moved) {
                // It moved before the press finished, so this is a scroll, not a drag
                this.cancelPress();
                this.drag.item = null;
            }
        }
    }

    // A phone sends pointercancel when it takes the gesture for scrolling, so both are needed
    @HostListener('document:pointerup')
    @HostListener('document:pointercancel')
    handleUp(): void {
        this.cancelPress();
        this.drag.item = null;
    }

    // Clear the press timer, both on lifting the finger and on a swipe
    private cancelPress(): void {
        clearTimeout(this.press.timer);
        this.press.timer = null;
        this.press.ready = false;
    }

    // Click and zoom: a click zooms the card, closing puts it back
    current: IMemoryCard = null;
    // The real width when open, narrower than 420 on a phone
    openWidth = 0;
    // Position before zooming, put back when the card closes
    private saved = { left: 0, top: 0 };

    // Clicking the card only zooms it in, so the text inside stays selectable
    handleCardClick(item: IMemoryCard): void {
        if (this.drag.moved) {
            this.drag.moved = false;
        } else if (!item.open) {
            this.openCard(item);
        }
    }

    // Zooming moves the card to the middle of the screen, the old position is saved first
    private openCard(item: IMemoryCard): void {
        // 420 is wider than a phone, so leave twenty pixels on each side
        const limit = document.documentElement.clientWidth - 40;
        let width: number = 0;
        if (this.big.width > limit) {
            width = limit;
        } else {
            width = this.big.width;
        }
        this.openWidth = width;
        this.saved.left = item.left;
        this.saved.top = item.top;
        // The wall's offset moves with the page, so measure it right now
        const rect = this.wall.nativeElement.getBoundingClientRect();
        item.left = Math.round((this.wallSize.width - width) / 2);
        item.top = Math.round((document.documentElement.clientHeight - this.big.height) / 2 - rect.top);
        item.z = 2002;
        item.anim = true;
        item.open = true;
        this.current = item;
    }

    closeCard(): void {
        if (this.current) {
            const item = this.current;
            item.left = this.saved.left;
            item.top = this.saved.top;
            this.maxZ = this.maxZ + 1;
            item.z = this.maxZ;
            item.open = false;
            this.current = null;
            // anim stays for 400ms, otherwise the way back jumps
            setTimeout(() => {
                item.anim = false;
            }, 400);
        }
    }
}