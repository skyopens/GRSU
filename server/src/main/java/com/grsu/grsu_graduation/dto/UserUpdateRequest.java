package com.grsu.grsu_graduation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 编辑管理员时提交的字段；用户名不允许修改，密码留空表示不改。 */
public class UserUpdateRequest {
    @NotNull
    private Long id;

    @NotBlank
    @Size(max = 64)
    private String displayName;

    private String password;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
