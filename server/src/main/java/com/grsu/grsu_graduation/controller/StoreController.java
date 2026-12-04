package com.grsu.grsu_graduation.controller;

import com.grsu.grsu_graduation.common.ApisResponse;
import com.grsu.grsu_graduation.common.QuerySupport;
import com.grsu.grsu_graduation.common.StatusCode;
import com.grsu.grsu_graduation.dto.StoreItemSaveRequest;
import com.grsu.grsu_graduation.dto.StoreItemsQuery;
import com.grsu.grsu_graduation.entity.StoreItem;
import com.grsu.grsu_graduation.entity.StoreSub;
import com.grsu.grsu_graduation.repository.StoreItemRepository;
import com.grsu.grsu_graduation.repository.StoreSubRepository;
import com.grsu.grsu_graduation.service.StoreQueryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

// 查询成功时 data 是密文；删除结果和错误响应可使用 qt.failures 中的键，由前端按当前语言处理。
@RestController
@RequestMapping("/apis/store")
public class StoreController {
    private static final int MAX_PAGE_SIZE = 200;

    private final StoreSubRepository subRepository;
    private final StoreItemRepository itemRepository;
    private final StoreQueryService queryService;

    public StoreController(
        StoreSubRepository subRepository,
        StoreItemRepository itemRepository,
        StoreQueryService queryService
    ) {
        this.subRepository = subRepository;
        this.itemRepository = itemRepository;
        this.queryService = queryService;
    }

    // 返回指定一级分类下的二级分类；每项保留空 data 数组，前端解密后与本地模式共用 IStoreSub[] 结构。
    @GetMapping("/subs")
    public ResponseEntity<ApisResponse<Object>> getSubs(@RequestParam("tab") String tab) {
        List<StoreSub> subs = subRepository.findByTabKeyOrderBySortOrderAsc(tab);
        ResponseEntity<ApisResponse<Object>> result;

        if (subs.isEmpty()) {
            result = ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ApisResponse<>(StatusCode.DATA_NOT_FOUND, "qt.failures.store_tab_not_found")
            );
        } else {
            result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, queryService.encryptSubs(subs)));
        }

        return result;
    }

    // 在指定二级分类中查询未删除道具，支持名称搜索和排序，并且只返回当前页。
    @GetMapping("/items")
    public ResponseEntity<ApisResponse<Object>> getItems(StoreItemsQuery queries) {
        ResponseEntity<ApisResponse<Object>> result;

        if (queries.getPageSize() < 1 || queries.getPageSize() > MAX_PAGE_SIZE) {
            result = badRequest("qt.failures.store_page_size_invalid");
        } else if (queries.getCurrentPage() < 1) {
            result = badRequest("qt.failures.store_current_page_invalid");
        } else {
            StoreSub subRow = subRepository.findByTabKeyAndSubKey(queries.getTab(), queries.getSub()).orElse(null);

            if (subRow == null) {
                result = notFound("qt.failures.store_sub_not_found");
            } else {
                String namePath = "$.name." + QuerySupport.resolveLang(queries.getLang());
                String kw = QuerySupport.likeKeyword(queries.getSearch());
                long total = itemRepository.countPage(subRow.getId(), namePath, kw);
                long maxPage = total == 0 ? 1 : Math.ceilDiv(total, queries.getPageSize());

                /*
                    分类存在但页码超出范围时仍返回 HTTP 200，并在密文中保留真实 total；
                    这不属于数据不存在，因此不使用 404。
                */
                if (queries.getCurrentPage() > maxPage) {
                    result = ResponseEntity.ok(new ApisResponse<>(
                        StatusCode.PAGE_OUT_OF_RANGE,
                        queryService.encryptPage(Collections.emptyList(), total)
                    ));
                } else {
                    int offset = (queries.getCurrentPage() - 1) * queries.getPageSize();
                    List<StoreItem> rows = findPage(subRow.getId(), namePath, kw, queries.getPageSize(), offset,
                        queries.getOrderBy());
                    result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, queryService.encryptPage(rows, total)));
                }
            }
        }
        return result;
    }

    @PostMapping("/items")
    public ResponseEntity<ApisResponse<Object>> createItem(@Valid @RequestBody StoreItemSaveRequest request) {
        ResponseEntity<ApisResponse<Object>> result;
        StoreSub sub = subRepository.findByTabKeyAndSubKey(request.getTab(), request.getSub()).orElse(null);
        if (sub == null) {
            result = notFound("qt.failures.store_sub_not_found");
        } else {
            StoreItem saved = queryService.create(sub, request);
            if (saved == null) {
                result = badRequest("qt.failures.store_picture_invalid");
            } else {
                result = ResponseEntity.status(HttpStatus.CREATED).body(new ApisResponse<>(StatusCode.OKAY, saved.getId()));
            }
        }
        return result;
    }

    @PutMapping("/items")
    public ResponseEntity<ApisResponse<Object>> updateItem(@Valid @RequestBody StoreItemSaveRequest request) {
        ResponseEntity<ApisResponse<Object>> result;
        StoreItem row = request.getId() == null ? null : queryService.findActive(request.getId());
        if (row == null) {
            result = notFound("qt.failures.store_item_not_found");
        } else if (!sameCategory(row, request)) {
            result = badRequest("qt.failures.store_category_mismatch");
        } else {
            StoreItem saved = queryService.update(row, request);
            if (saved == null) {
                result = badRequest("qt.failures.store_picture_invalid");
            } else {
                result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, saved.getId()));
            }
        }
        return result;
    }

    private boolean sameCategory(StoreItem row, StoreItemSaveRequest request) {
        StoreSub sub = subRepository.findById(row.getSubId()).orElse(null);
        return sub != null && sub.getTabKey().equals(request.getTab()) && sub.getSubKey().equals(request.getSub());
    }

    @DeleteMapping("/items")
    public ResponseEntity<ApisResponse<Object>> deleteItem(@RequestParam("id") Long id) {
        ResponseEntity<ApisResponse<Object>> result;
        StoreItem row = queryService.findActive(id);
        if (row == null) {
            result = notFound("qt.failures.store_item_not_found");
        } else {
            queryService.softDelete(row);
            result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, "qt.failures.delete_success"));
        }
        return result;
    }

    // 四种排序参数分别对应固定的预写查询；未知值使用默认顺序，不把外部输入拼进排序 SQL。
    private List<StoreItem> findPage(Long subId, String namePath, String kw, int size, int offset, String orderBy) {
        List<StoreItem> result;
        String sort = orderBy == null ? "" : orderBy;

        switch (sort) {
            case "name":
                result = itemRepository.findPageByName(subId, namePath, kw, size, offset);
                break;
            case "price_asc":
                result = itemRepository.findPageByPriceAsc(subId, namePath, kw, size, offset);
                break;
            case "price_desc":
                result = itemRepository.findPageByPriceDesc(subId, namePath, kw, size, offset);
                break;
            default:
                result = itemRepository.findPageDefault(subId, namePath, kw, size, offset);
                break;
        }
        return result;
    }

    private ResponseEntity<ApisResponse<Object>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApisResponse<>(StatusCode.BAD_REQUEST, message));
    }

    private ResponseEntity<ApisResponse<Object>> notFound(String message) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApisResponse<>(StatusCode.DATA_NOT_FOUND, message));
    }
}