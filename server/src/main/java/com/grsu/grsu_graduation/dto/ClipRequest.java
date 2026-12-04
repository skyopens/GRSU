package com.grsu.grsu_graduation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Create and update use the same body. Only external YouTube and bilibili videos are accepted here.
public class ClipRequest {
    private Long id;

    @NotBlank(message = "qt.failures.clip_category_required")
    @Pattern(regexp = "beginner|intermediate|advanced|other", message = "qt.failures.clip_category_invalid")
    private String category;

    @Valid
    @NotNull(message = "qt.failures.clip_title_required")
    private LocalizedText title;

    @Valid
    @NotNull(message = "qt.failures.clip_desc_required")
    private LocalizedText desc;

    @NotBlank(message = "qt.failures.clip_platform_required")
    @Pattern(regexp = "youtube|bilibili", message = "qt.failures.clip_platform_invalid")
    private String platform;

    @NotBlank(message = "qt.failures.clip_src_required")
    @Pattern(regexp = "^https?://.+", message = "qt.failures.clip_src_invalid")
    @Size(max = 500, message = "qt.failures.clip_src_too_long")
    private String src;

    @NotBlank(message = "qt.failures.clip_poster_required")
    @Pattern(regexp = "^https?://.+", message = "qt.failures.clip_poster_invalid")
    @Size(max = 1000, message = "qt.failures.clip_poster_too_long")
    private String poster;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public LocalizedText getTitle() {
        return title;
    }

    public void setTitle(LocalizedText title) {
        this.title = title;
    }

    public LocalizedText getDesc() {
        return desc;
    }

    public void setDesc(LocalizedText desc) {
        this.desc = desc;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getSrc() {
        return src;
    }

    public void setSrc(String src) {
        this.src = src;
    }

    public String getPoster() {
        return poster;
    }

    public void setPoster(String poster) {
        this.poster = poster;
    }

    public static class LocalizedText {
        @NotBlank(message = "qt.failures.zh_cn_required")
        private String zh_CN;

        @NotBlank(message = "qt.failures.en_us_required")
        private String en_US;

        @NotBlank(message = "qt.failures.ru_ru_required")
        private String ru_RU;

        @NotBlank(message = "qt.failures.be_by_required")
        private String be_BY;

        public String getZh_CN() {
            return zh_CN;
        }

        public void setZh_CN(String zh_CN) {
            this.zh_CN = zh_CN;
        }

        public String getEn_US() {
            return en_US;
        }

        public void setEn_US(String en_US) {
            this.en_US = en_US;
        }

        public String getRu_RU() {
            return ru_RU;
        }

        public void setRu_RU(String ru_RU) {
            this.ru_RU = ru_RU;
        }

        public String getBe_BY() {
            return be_BY;
        }

        public void setBe_BY(String be_BY) {
            this.be_BY = be_BY;
        }
    }
}