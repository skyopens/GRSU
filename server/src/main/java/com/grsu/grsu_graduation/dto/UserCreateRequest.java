package com.grsu.grsu_graduation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 新增管理员时提交的字段；用户名只允许字母和数字，4 到 16 位。 */
public class UserCreateRequest {
    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9]{4,16}", message = "qt.failures.username_invalid")
    private String username;

    @NotBlank
    @Size(max = 64)
    private String displayName;

    @NotBlank
    @Size(min = 4, max = 16, message = "qt.failures.password_length_invalid")
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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
