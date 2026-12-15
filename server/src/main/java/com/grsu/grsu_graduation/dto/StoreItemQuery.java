package com.grsu.grsu_graduation.dto;

/**
 * 商城道具列表的查询参数。
 * Spring自动把?tab=&sub=&pageSize=&currentPage=&search=&orderBy=&lang=绑定到本对象，
 * 字段与前端apis/store.ts里getData传入的查询参数一致。
 * search、orderBy、lang可省略，默认分别是不筛选、默认排序、中文。
 */
public class StoreItemQuery {
    private String tab;
    private String sub;
    private int pageSize = 20;
    private int currentPage = 1;
    private String search = "";
    private String orderBy = "default";
    private String lang = "zh_CN";

    public String getTab() {
        return tab;
    }

    public void setTab(String tab) {
        this.tab = tab;
    }

    public String getSub() {
        return sub;
    }

    public void setSub(String sub) {
        this.sub = sub;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public String getSearch() {
        return search;
    }

    public void setSearch(String search) {
        this.search = search;
    }

    public String getOrderBy() {
        return orderBy;
    }

    public void setOrderBy(String orderBy) {
        this.orderBy = orderBy;
    }

    public String getLang() {
        return lang;
    }

    public void setLang(String lang) {
        this.lang = lang;
    }
}