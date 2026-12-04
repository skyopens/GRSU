package com.grsu.grsu_graduation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 新增和编辑共用同一个请求体；本期只接受 YouTube 和 B 站外链。
public class ClipRequest {
    private Long id;

    @NotBlank
    @Pattern(regexp = "beginner|intermediate|advanced|other")
    private String category;

    @Valid
    @NotNull
    private LocalizedText title;

    @Valid
    @NotNull
    private LocalizedText desc;

    @NotBlank
    @Pattern(regexp = "youtube|bilibili")
    private String platform;

    @NotBlank
    @Pattern(regexp = "^https?://.+")
    @Size(max = 500)
    private String src;

    @NotBlank
    @Pattern(regexp = "^https?://.+")
    @Size(max = 1000)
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
        @NotBlank
        private String zh_CN;

        @NotBlank
        private String en_US;

        @NotBlank
        private String ru_RU;

        @NotBlank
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