package com.grsu.grsu_graduation.service;

import com.grsu.grsu_graduation.dto.AccountUpdateRequest;
import com.grsu.grsu_graduation.dto.LoginResponse;
import com.grsu.grsu_graduation.entity.Session;
import com.grsu.grsu_graduation.entity.User;
import com.grsu.grsu_graduation.repository.SessionRepository;
import com.grsu.grsu_graduation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

/** 创建和校验登录会话；数据库只保存令牌的SHA-256摘要，不保存原始令牌。 */
@Service
public class AuthService {
    public static final int TYPE_OWNER = 0;
    public static final int TYPE_USER = 1;

    private final UserRepository users;
    private final SessionRepository sessions;
    private final PasswordHasher hasher;
    private final SecureRandom random = new SecureRandom();
    private final long sessionKeepHours;

    public AuthService(
        UserRepository users,
        SessionRepository sessions,
        PasswordHasher hasher,
        @Value("${auth.session_users_keep_hours}") long sessionKeepHours
    ) {
        this.users = users;
        this.sessions = sessions;
        this.hasher = hasher;
        this.sessionKeepHours = sessionKeepHours;
    }

    /** 校验账号和密码；成功时创建会话并返回原始令牌，失败时返回null。 */
    @Transactional
    public LoginResponse login(String username, String password) {
        sessions.deleteByExpiresAtBefore(LocalDateTime.now());
        User user = users.findByUsername(username).orElse(null);
        LoginResponse result;
        if (user != null && (TYPE_OWNER == user.getType() || TYPE_USER == user.getType())
            && hasher.verify(password, user.getPasswordHash())) {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String token = HexFormat.of().formatHex(bytes);
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(sessionKeepHours);
            sessions.save(new Session(sha256Hex(token), user.getId(), expiresAt));
            result = new LoginResponse(token, user.getDisplayName(), user.getType(), expiresAt);
        } else {
            result = null;
        }
        return result;
    }

    // 昵称和密码在同一个事务里更新；密码为空时只改昵称，改密码后清掉该用户的全部会话。
    @Transactional
    public String updateAccount(User user, AccountUpdateRequest request) {
        String result = "";
        boolean changePassword = request.getPassword() != null && request.getPassword().length() > 0;
        if (changePassword) {
            if (request.getCurrentPassword() == null || !hasher.verify(request.getCurrentPassword(), user.getPasswordHash())) {
                result = "qt.failures.current_password_invalid";
            } else if (request.getPassword().length() < 4) {
                result = "qt.failures.password_too_short";
            } else if (request.getPassword().length() > 16) {
                result = "qt.failures.password_too_long";
            } else if (!request.getPassword().equals(request.getPasswordAgain())) {
                result = "qt.failures.password_mismatch";
            }
        }

        if (result.isEmpty()) {
            user.setDisplayName(request.getDisplayName().trim());
            if (changePassword) {
                user.setPasswordHash(hasher.hash(request.getPassword()));
                sessions.deleteByUserId(user.getId());
            }
            users.save(user);
        }
        return result;
    }

    /** 按原始令牌的摘要删除对应会话；会话不存在时不做处理。 */
    @Transactional
    public void logout(String token) {
        Session session = sessions.findByTokenHash(sha256Hex(token)).orElse(null);
        if (session != null) {
            sessions.delete(session);
        }
    }

    /** 校验会话是否未过期，且关联用户仍是有效账号；校验失败时返回null。 */
    @Transactional(readOnly = true)
    public User validate(String token) {
        Session session = sessions.findByTokenHash(sha256Hex(token)).orElse(null);
        User result;
        if (session != null && session.getExpiresAt().isAfter(LocalDateTime.now())) {
            User user = users.findById(session.getUserId()).orElse(null);
            if (user != null && (TYPE_OWNER == user.getType() || TYPE_USER == user.getType())) {
                result = user;
            } else {
                result = null;
            }
        } else {
            result = null;
        }
        return result;
    }

    /** 从请求头取出当前登录的人；没登录或会话过期时返回null。 */
    public User currentUser(String authorization) {
        User result;
        String token = bearerToken(authorization);
        if (token == null) {
            result = null;
        } else {
            result = validate(token);
        }
        return result;
    }

    /** 从Authorization头提取Bearer后的令牌；格式不符时返回null。 */
    public static String bearerToken(String authorization) {
        String result = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            result = authorization.substring("Bearer ".length()).trim();
        }
        return result;
    }

    /** 计算UTF-8文本的SHA-256摘要，并返回小写十六进制字符串。 */
    public static String sha256Hex(String text) {
        String result;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            result = HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
        return result;
    }
}