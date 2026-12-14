package com.grsu.grsu_graduation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class MemoryCreateRequest {
    @NotBlank
    @Size(min = 4, max = 16, message = "qt.failures.memory_nickname_invalid")
    private String nickname;

    @NotBlank
    @Size(min = 4, max = 400, message = "qt.failures.memory_content_invalid")
    private String content;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}