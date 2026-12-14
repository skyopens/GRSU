package com.grsu.grsu_graduation.dto;

import com.grsu.grsu_graduation.entity.Memory;

import java.time.format.DateTimeFormatter;

// 日期在出接口前就格式化好，前端直接显示
public class MemoryResponse {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");

    private Long id;
    private String nickname;
    private String content;
    private String createdAt;

    public MemoryResponse(Memory memory) {
        this.id = memory.getId();
        this.nickname = memory.getNickname();
        this.content = memory.getContent();
        this.createdAt = memory.getCreatedAt().format(FORMATTER);
    }

    public Long getId() {
        return id;
    }

    public String getNickname() {
        return nickname;
    }

    public String getContent() {
        return content;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}