import { Component, OnDestroy, TemplateRef, ViewChild } from '@angular/core';
import { NgForm } from '@angular/forms';
import { TranslateService } from '@ngx-translate/core';
import { PageChangedEvent } from 'ngx-bootstrap/pagination';
import { BsModalRef, BsModalService } from 'ngx-bootstrap/modal';
import { ActivatedRoute } from '@angular/router';
import { Subscription } from 'rxjs';
import { take } from 'rxjs/operators';
import { NotificationsService, NotificationType } from 'angular2-notifications';
import { StoreService } from 'src/app/data/store_service';
import { IStoreSub, StoreItem, StoreItemSaveData } from 'src/app/apis/store';
import { AuthService } from 'src/app/shared/auth_service';

@Component({
    selector: 'app-store-menu',
    templateUrl: './store.component.html',
    styles: [`
        .btn_search > i { display: inline-block; transform: scale(1.3); }
        .content_box {
            margin: 0 -15px;
            padding-top: 15px;
            .pic_case { align-items: center; }
            .pic_box {
                width: 80px;
                height: 80px;
                padding: 6px;
                background-color:#444;
                box-sizing: border-box;
                .pic { width: 100%; height: 100%; }
            }
        }
        .desc { font-size: 0.8rem; }
        .price_box {
            justify-content: space-between;
            .price { min-width: 40px; margin-right: 10px; }
        }
        .detail_box {
            .introduce { min-height: 60px; }
            .pic_box {
                margin-top: 40px;
                .pic { width: 70px; }
            }
            .btn_box {
                display: flex;
                justify-content: flex-end;
                > button { border-radius: 4px; }
            }
        }
        .btn_purchase {
            padding-bottom: 2px; align-content: end;
            > button { border-radius: 4px; box-sizing: content-box; }
        }
        .pagination_box { width: 100%; display: flex; justify-content: center; margin-top: 1rem; }
        .price_box > span { display: inline-block; width: 80px; }
        .upload_preview { display: block; width: 120px; max-height: 120px; object-fit: contain; margin-top: 10px; }
        .language_group { padding: 15px 0; border-bottom: 1px solid #d7d7d7; }
        @media (min-width: 768px) {
            .price_box { display: flex; }
        }
	`]
})
export class StoreComponent implements OnDestroy {
    itemOrder: { label: string; value: string; } = { label: '', value: 'default' }; // 排序文案走 i18n（qt.branch.sorts），value 是后端 orderBy 的白名单键
    itemOptionsOrders: { label: string; value: string; }[] = [];
    dataList: StoreItem[] = [];
    tabList: IStoreSub[] = [];
    activeIdx = 0;
    lang = 'zh_CN';
    routeKey: string;
    pager = { page: 1, size: 12, total: 0 };
    searchKey = '';
    detail: StoreItem = {} as StoreItem;
    private langSub: Subscription;

    // 新增和编辑共用这份数据；picture 只保存新选择的 base64，不保存接口返回的哈希路径。
    // Create and edit share this model; picture contains only a newly selected data URL, never the returned hashed path.
    @ViewChild('detailTemplate', { static: false }) detailTemplate!: TemplateRef<any>;
    @ViewChild('editorTemplate', { static: false }) editorTemplate!: TemplateRef<any>;
    detailModal!: BsModalRef;
    editorModal!: BsModalRef;
    dataForm: StoreItemSaveData = {} as StoreItemSaveData;
    deleteTarget: StoreItem = null;
    currentPicture = '';
    pictureData = '';
    pictureError = '';
    // custom-file 的 label 不会自己显示文件名，Bootstrap 4 靠插件做这件事，这里手动存一份。
    // Bootstrap 4 needs its custom-file plugin to show the file name; store it here instead.
    pictureName = '';
    isAdmin = false;
    readonly languages = [{
        key: 'zh_CN', label: '中文'
    }, {
        key: 'en_US', label: 'English'
    }, {
        key: 'ru_RU', label: 'Русский'
    }, {
        key: 'be_BY', label: 'Беларуская'
    }];
    readonly units = ['count', 'year', 'month', 'day'];
    readonly editorConfig = { backdrop: true, class: 'modal-right' };
    private readonly pictureTypes = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];

    constructor(
        private route: ActivatedRoute,
        private translate: TranslateService,
        private store: StoreService,
        private auth: AuthService,
        private modalService: BsModalService,
        private notifications: NotificationsService
    ) {
        const info = this.auth.getInfo();
        this.isAdmin = false;
        if (this.store.hasBackend()) {
            if (this.auth.getToken() != null && info != null) {
                this.isAdmin = info.type === 0;
            }
        }
        this.lang = this.translate.currentLang;
        this.refreshSorts();
        this.langSub = this.translate.onLangChange.subscribe((ev) => {
            this.lang = ev.lang;
            this.refreshSorts();
        });
        this.routeKey = this.route.snapshot.data.tab;
        this.resetForm();
        this.store.getSubs({ tab: this.routeKey }).subscribe((subs) => {
            this.tabList = subs;
            this.handleChangeTab(0);
        });
    }

    // 切语言时换文案、保住当前选中的 value；词条缺失就保持原样，不让整页崩掉
    private refreshSorts(): void {
        const options = this.translate.instant('qt.branch.sorts');

        if (Array.isArray(options)) {
            const current = options.filter((item) => {
                return item.value === this.itemOrder.value;
            })[0];
            this.itemOptionsOrders = options;
            this.itemOrder = current ? current : options[0];
        }
    }

    handleChangeTab(idx: number): void {
        this.activeIdx = idx;
        this.pager.page = 1;
        this.dataList = [];
        this.pager.total = 0;
        this.searchKey = '';
        this.requestData();
    }

    requestData(): void {
        const sub = this.tabList[this.activeIdx];
        if (sub) {
            const queries = {
                tab: this.routeKey,
                sub: sub.key,
                pageSize: this.pager.size,
                currentPage: this.pager.page,
                search: this.searchKey.trim(),
                orderBy: this.itemOrder.value,
                lang: this.lang
            };
            this.store.getData(queries).subscribe((res) => {
                // 删掉最后一页的最后一条会让页码越界：先夹回合法页再重取，不渲染那一屏空列表
                // A delete can leave the page out of range: clamp it and refetch before rendering an empty grid.
                const maxPage = Math.max(1, Math.ceil(res.total / this.pager.size));
                if (this.pager.page > maxPage) {
                    this.pager.page = maxPage;
                    this.requestData();
                } else {
                    this.dataList = res.items;
                    this.pager.total = res.total;
                }
            });
        }
    }

    handlePageChange(ev: PageChangedEvent): void {
        // 切 tab 时 pager.page 已被重置为 1，ngModel 会回写并再触发一次 pageChanged，这里挡掉重复请求
        if (ev.page !== this.pager.page) {
            this.pager.page = ev.page;
            this.requestData();
        }
    }

    handleSearch(): void {
        this.pager.page = 1;
        this.requestData();
    }

    onChangeOrderBy(item: { label: string; value: string; }): void {
        this.itemOrder = item;
        this.pager.page = 1;
        this.requestData();
    }

    openModal(item: StoreItem): void {
        const price = item.price_normal;
        item.price_list = [{
            currency: this.translate.instant(`qt.branch.store.currency_QD`),
            type: 'info',
            price: (price * 10).toFixed(0),
        }, {
            currency: this.translate.instant(`qt.branch.store.currency_QB`),
            type: 'primary',
            price: price.toFixed(1),
        }, {
            currency: this.translate.instant(`qt.branch.store.currency_KB`),
            type: 'success',
            price: (price * 100).toFixed(0)
        }];
        item.text_unit = this.translate.instant(item.unit === 'count' ? 'qt.branch.store.amount' : 'qt.branch.store.duration');
        this.detail = item;
        // 每次打开详情都回到详情视图，避免上次没确认完的删除目标残留到下一个道具。
        // Always start from the detail view so an abandoned confirm cannot leak into the next item.
        this.deleteTarget = null;
        this.detailModal = this.modalService.show(this.detailTemplate);
    }

    // 深拷贝四语字段，避免编辑尚未保存时直接改动详情和列表对象。
    // Clone multilingual fields so cancelling an edit cannot mutate the visible item.
    openEditor(item?: StoreItem): void {
        this.resetForm();
        if (item) {
            this.dataForm.id = item.id;
            this.dataForm.name = Object.assign({}, item.name);
            this.dataForm.desc = Object.assign({}, item.desc);
            this.dataForm.amount = item.amount;
            this.dataForm.unit = item.unit;
            this.dataForm.price_normal = item.price_normal;
            this.dataForm.price_member = item.price_member;
            this.currentPicture = item.picture;
        }
        if (item && this.detailModal) {
            // 等详情弹框的关闭动画走完再开编辑框，否则两层遮罩会叠在一起
            // Wait for the detail modal to finish closing, otherwise the two backdrops stack up
            this.modalService.onHidden.pipe(take(1)).subscribe(() => {
                this.editorModal = this.modalService.show(this.editorTemplate, this.editorConfig);
            });
            this.detailModal.hide();
        } else {
            this.editorModal = this.modalService.show(this.editorTemplate, this.editorConfig);
        }
    }

    private resetForm(): void {
        const sub = this.tabList[this.activeIdx];
        this.dataForm = {
            tab: this.routeKey,
            sub: sub ? sub.key : '',
            name: { zh_CN: '', en_US: '', ru_RU: '', be_BY: '' },
            desc: { zh_CN: '', en_US: '', ru_RU: '', be_BY: '' },
            amount: 0,
            unit: 'count',
            price_normal: 0,
            price_member: 0
        };
        this.currentPicture = '';
        this.pictureData = '';
        this.pictureError = '';
        this.pictureName = '';
    }

    // 前端先检查 MIME 和 100KB 上限，后端还会检查文件头，不能只信任浏览器声明。
    // Check MIME and the 100KB limit here; the backend independently verifies the file signature.
    onPictureChange(event: Event): void {
        const input = event.target as HTMLInputElement;
        const file = input.files && input.files[0];
        this.pictureData = '';
        this.pictureError = '';
        this.pictureName = '';
        if (file) {
            if (this.pictureTypes.indexOf(file.type) < 0) {
                this.pictureError = 'qt.branch.store.picture_type_error';
                input.value = '';
            } else if (file.size > 102400) {
                this.pictureError = 'qt.branch.store.picture_size_error';
                input.value = '';
            } else {
                this.pictureName = file.name;
                const reader = new FileReader();
                reader.onload = () => {
                    this.pictureData = reader.result as string;
                };
                reader.onerror = () => {
                    this.pictureError = 'qt.branch.store.picture_read_error';
                    this.pictureName = '';
                    input.value = '';
                };
                reader.readAsDataURL(file);
            }
        }
    }

    saveData(form: NgForm): void {
        const pictureMissing = !this.dataForm.id && !this.pictureData;
        if (form.valid && !pictureMissing && !this.pictureError) {
            const payload = Object.assign({}, this.dataForm);
            if (this.pictureData) {
                payload.picture = this.pictureData;
            }
            const request = payload.id ? this.store.updateItem(payload) : this.store.createItem(payload);
            request.subscribe(() => {
                this.editorModal.hide();
                this.notify('qt.branch.store.save_success');
                this.requestData();
            });
        }
    }

    // 确认框和详情共用一个弹框，只切换内容；这样始终只有一层 modal，遮罩由 ngx-bootstrap 正常创建。
    // The confirm shares the detail modal and only swaps the body, so there is always one layer and the backdrop is created normally.
    openDelete(item: StoreItem): void {
        this.deleteTarget = item;
    }

    // 点「否」只是切回详情，弹框不关。
    // Choosing "No" only switches back to the detail view; the dialog stays open.
    cancelDelete(): void {
        this.deleteTarget = null;
    }

    confirmDelete(): void {
        if (this.deleteTarget && this.deleteTarget.id) {
            this.store.deleteItem({ id: this.deleteTarget.id }).subscribe(() => {
                this.deleteTarget = null;
                if (this.detailModal) {
                    this.detailModal.hide();
                }
                this.notify('qt.branch.store.delete_success');
                this.requestData();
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