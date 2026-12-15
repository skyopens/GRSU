package com.grsu.grsu_graduation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * 商城道具。payload保存单条道具的明文JSON（picture/name/desc/amount/unit/price_*），
 * 其中picture存原始相对路径（如decoration/sugar_bubbles/1.png），
 * 通过API返回时才用storeSalt哈希成公开文件名。
 */
@Entity
@Table(name = "store_item", indexes = {
    @Index(name = "idx_store_item_sub", columnList = "sub_id, sort_order")
})
public class StoreItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sub_id", nullable = false)
    private Long subId;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "is_deleted", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isDeleted = false;

    public StoreItem() {}

    public StoreItem(Long subId, Integer sortOrder, String payload) {
        this.subId = subId;
        this.sortOrder = sortOrder;
        this.payload = payload;
    }

    public Long getId() {
        return id;
    }

    public Long getSubId() {
        return subId;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }
}