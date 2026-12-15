package com.grsu.grsu_graduation.dto;

import java.util.List;

/**
 * 分页响应体：当前页条目items与匹配总数total，对应前端data/api_service.ts里的IPage&lt;T&gt;。
 */
public class PageResponse<T> {
    private List<T> items;
    private long total;

    public PageResponse() {}

    public PageResponse(List<T> items, long total) {
        this.items = items;
        this.total = total;
    }

    public List<T> getItems() {
        return items;
    }

    public void setItems(List<T> items) {
        this.items = items;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }
}