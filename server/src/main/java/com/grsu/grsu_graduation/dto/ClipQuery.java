package com.grsu.grsu_graduation.dto;

/** 视频列表的查询参数，字段名跟前端apis/clip.ts里getClips传的对象一一对应。 */
public class ClipQuery {
    private String category = "";
    private String search = "";
    private String lang = "zh_CN";
    private boolean recheck = false;

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSearch() {
        return search;
    }

    public void setSearch(String search) {
        this.search = search;
    }

    public String getLang() {
        return lang;
    }

    public void setLang(String lang) {
        this.lang = lang;
    }

    public boolean isRecheck() {
        return recheck;
    }

    public void setRecheck(boolean recheck) {
        this.recheck = recheck;
    }
}