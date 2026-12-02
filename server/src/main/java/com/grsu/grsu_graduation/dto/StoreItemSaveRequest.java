package com.grsu.grsu_graduation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Shared create/update body. picture is a data URL only when the administrator selects a new image.
public class StoreItemSaveRequest {
    private Long id;

    @NotBlank(message = "tab is required")
    private String tab;

    @NotBlank(message = "sub is required")
    private String sub;

    @Valid
    @NotNull(message = "name is required")
    private LocalizedText name;

    @Valid
    @NotNull(message = "desc is required")
    private LocalizedText desc;

    @Size(max = 140000, message = "picture is too large")
    private String picture;

    @NotNull(message = "amount is required")
    @Min(value = 0, message = "amount must be greater than or equal to 0")
    private Integer amount;

    @NotBlank(message = "unit is required")
    @Pattern(regexp = "count|year|month|day", message = "unit 必须是 count/year/month/day")
    private String unit;

    @NotNull(message = "price_normal is required")
    @DecimalMin(value = "0.0", message = "price_normal must be greater than or equal to 0")
    @Digits(integer = 10, fraction = 1, message = "price_normal allows at most one decimal place")
    private Double price_normal;

    @NotNull(message = "price_member is required")
    @DecimalMin(value = "0.0", message = "price_member must be greater than or equal to 0")
    @Digits(integer = 10, fraction = 1, message = "price_member allows at most one decimal place")
    private Double price_member;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public LocalizedText getName() {
        return name;
    }

    public void setName(LocalizedText name) {
        this.name = name;
    }

    public LocalizedText getDesc() {
        return desc;
    }

    public void setDesc(LocalizedText desc) {
        this.desc = desc;
    }

    public String getPicture() {
        return picture;
    }

    public void setPicture(String picture) {
        this.picture = picture;
    }

    public Integer getAmount() {
        return amount;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Double getPrice_normal() {
        return price_normal;
    }

    public void setPrice_normal(Double price_normal) {
        this.price_normal = price_normal;
    }

    public Double getPrice_member() {
        return price_member;
    }

    public void setPrice_member(Double price_member) {
        this.price_member = price_member;
    }

    // Property names intentionally match the existing four-language JSON objects.
    public static class LocalizedText {
        @NotBlank(message = "zh_CN is required")
        private String zh_CN;

        @NotBlank(message = "en_US is required")
        private String en_US;

        @NotBlank(message = "ru_RU is required")
        private String ru_RU;

        @NotBlank(message = "be_BY is required")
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