package com.grsu.grsu_graduation.service;

import com.grsu.grsu_graduation.dto.UserCreateRequest;
import com.grsu.grsu_graduation.dto.UserResponse;
import com.grsu.grsu_graduation.dto.UserUpdateRequest;
import com.grsu.grsu_graduation.entity.User;
import com.grsu.grsu_graduation.repository.SessionRepository;
import com.grsu.grsu_graduation.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** 用户管理的读写逻辑；只有超级管理员能调到这里，权限判断在 UserController。 */
@Service
public class UserService {
    private final UserRepository users;
    private final SessionRepository sessions;
    private final PasswordHasher hasher;

    public UserService(UserRepository users, SessionRepository sessions, PasswordHasher hasher) {
        this.users = users;
        this.sessions = sessions;
        this.hasher = hasher;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        List<UserResponse> result = new ArrayList<>();
        for (User user : users.findAllByOrderByIdAsc()) {
            result.add(new UserResponse(user));
        }
        return result;
    }

    // 返回空串表示成功，否则返回前端要翻译的失败键。
    @Transactional
    public String create(UserCreateRequest request) {
        String result = "";
        if (users.findByUsername(request.getUsername()).isPresent()) {
            result = "qt.failures.username_exists";
        } else {
            users.save(new User(request.getUsername(), hasher.hash(request.getPassword()),
                request.getDisplayName().trim(), AuthService.TYPE_ADMIN));
        }
        return result;
    }

    @Transactional
    public String update(UserUpdateRequest request) {
        String result = "";
        User user = users.findById(request.getId()).orElse(null);
        if (user == null) {
            result = "qt.failures.user_not_found";
        } else if (request.getPassword() != null && request.getPassword().length() > 0) {
            if (request.getPassword().length() < 4 || request.getPassword().length() > 16) {
                result = "qt.failures.password_length_invalid";
            } else {
                user.setDisplayName(request.getDisplayName().trim());
                user.setPasswordHash(hasher.hash(request.getPassword()));
                users.save(user);
                // 密码变了，该用户手上的会话全部作废
                sessions.deleteByUserId(user.getId());
            }
        } else {
            user.setDisplayName(request.getDisplayName().trim());
            users.save(user);
        }
        return result;
    }

    // 硬删：先清会话再删记录，避免 session 表留下指向已删除用户的悬挂行。
    @Transactional
    public String delete(Long id, Long currentUserId) {
        String result = "";
        if (id.equals(currentUserId)) {
            result = "qt.failures.user_delete_self";
        } else {
            User user = users.findById(id).orElse(null);
            if (user == null) {
                result = "qt.failures.user_not_found";
            } else {
                sessions.deleteByUserId(id);
                users.delete(user);
            }
        }
        return result;
    }
}
