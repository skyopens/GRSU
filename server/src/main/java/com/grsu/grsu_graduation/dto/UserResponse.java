package com.grsu.grsu_graduation.dto;

import com.grsu.grsu_graduation.entity.User;

/** 用户列表里的一行；不包含密码哈希。 */
public class UserResponse {
    private Long id;

    private String username;

    private String displayName;

    private Integer type;

    public UserResponse(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.displayName = user.getDisplayName();
        this.type = user.getType();
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Integer getType() {
        return type;
    }
}
