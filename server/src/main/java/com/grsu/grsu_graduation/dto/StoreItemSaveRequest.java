package com.grsu.grsu_graduation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 新增和编辑共用同一个请求体；只有管理员重新选择图片时，picture 才携带 data URL。
public class StoreItemSaveRequest {
    private Long id;

    @NotBlank
    private String tab;

    @NotBlank
    private String sub;

    @Valid
    @NotNull
    private LocalizedText name;

    @Valid
    @NotNull
    private LocalizedText desc;

    @Size(max = 140000)
    private String picture;

    @NotNull
    @Min(value = 0)
    private Integer amount;

    @NotBlank
    @Pattern(regexp = "count|year|month|day")
    private String unit;

    @NotNull
    @DecimalMin(value = "0.0")
    @Digits(integer = 4, fraction = 1, message = "qt.failures.store_price_digits_invalid")
    private Double price_normal;

    @NotNull
    @DecimalMin(value = "0.0")
    @Digits(integer = 4, fraction = 1, message = "qt.failures.store_price_digits_invalid")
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

    // 属性名直接对应四语 JSON 的键，序列化时不需要再做字段映射。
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