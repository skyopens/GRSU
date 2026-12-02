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

// On success data is a ciphertext message; on failure data is a plaintext error message, and the frontend decides by status.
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

    // List of second-level categories. After decryption data is IStoreSub[], with an empty data array on each entry.
    @GetMapping("/subs")
    public ResponseEntity<ApisResponse<Object>> getSubs(@RequestParam("tab") String tab) {
        List<StoreSub> subs = subRepository.findByTabKeyOrderBySortOrderAsc(tab);
        ResponseEntity<ApisResponse<Object>> result;

        if (subs.isEmpty()) {
            result = ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ApisResponse<>(StatusCode.DATA_NOT_FOUND, "一级分类不存在：" + tab)
            );
        } else {
            result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, queryService.encryptSubs(subs)));
        }

        return result;
    }

    // One page of active items in a category, filtered by name and ordered by the requested key.
    @GetMapping("/items")
    public ResponseEntity<ApisResponse<Object>> getItems(StoreItemsQuery queries) {
        ResponseEntity<ApisResponse<Object>> result;

        if (queries.getPageSize() < 1 || queries.getPageSize() > MAX_PAGE_SIZE) {
            result = badRequest("pageSize 必须在 1.." + MAX_PAGE_SIZE);
        } else if (queries.getCurrentPage() < 1) {
            result = badRequest("currentPage 必须大于等于 1");
        } else {
            StoreSub subRow = subRepository.findByTabKeyAndSubKey(queries.getTab(), queries.getSub()).orElse(null);

            if (subRow == null) {
                result = notFound("二级分类不存在：" + queries.getTab() + "/" + queries.getSub());
            } else {
                String namePath = "$.name." + QuerySupport.resolveLang(queries.getLang());
                String kw = QuerySupport.likeKeyword(queries.getSearch());
                long total = itemRepository.countPage(subRow.getId(), namePath, kw);
                long maxPage = total == 0 ? 1 : Math.ceilDiv(total, queries.getPageSize());

                /*
                    The category exists but the page is out of range: the request itself is fine, so HTTP 200,
                    and status tells the frontend "the page is too high, data is not missing"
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
            result = notFound("二级分类不存在：" + request.getTab() + "/" + request.getSub());
        } else {
            StoreItem saved = queryService.create(sub, request);
            if (saved == null) {
                result = badRequest("图片必须是有效的 jpg/png/webp/gif，且不超过 100KB");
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
            result = notFound("道具不存在或已删除：" + request.getId());
        } else if (!sameCategory(row, request)) {
            result = badRequest("tab/sub 与道具当前分类不一致");
        } else {
            StoreItem saved = queryService.update(row, request);
            if (saved == null) {
                result = badRequest("图片必须是有效的 jpg/png/webp/gif，且不超过 100KB");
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
            result = notFound("道具不存在或已删除：" + id);
        } else {
            queryService.softDelete(row);
            result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, "deleted successfully"));
        }
        return result;
    }

    // Only the four known keys pick a statement; anything else keeps the default order.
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