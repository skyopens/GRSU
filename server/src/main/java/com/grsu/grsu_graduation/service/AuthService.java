package com.grsu.grsu_graduation.service;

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

/** Creates and validates admin sessions; only SHA-256 hashes of tokens are stored. */
@Service
public class AuthService {
    public static final int TYPE_ADMIN = 0;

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

    /** Returns a login response for valid admin credentials, or null. */
    @Transactional
    public LoginResponse login(String username, String password) {
        sessions.deleteByExpiresAtBefore(LocalDateTime.now());
        User user = users.findByUsername(username).orElse(null);
        LoginResponse result;
        if (user != null && TYPE_ADMIN == user.getType() && hasher.verify(password, user.getPasswordHash())) {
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

    /** Deletes the session matching the raw token, if it exists. */
    @Transactional
    public void logout(String token) {
        Session session = sessions.findByTokenHash(sha256Hex(token)).orElse(null);
        if (session != null) {
            sessions.delete(session);
        }
    }

    /** Returns the admin user for a valid, unexpired token, or null. */
    @Transactional(readOnly = true)
    public User validate(String token) {
        Session session = sessions.findByTokenHash(sha256Hex(token)).orElse(null);
        User result;
        if (session != null && session.getExpiresAt().isAfter(LocalDateTime.now())) {
            User user = users.findById(session.getUserId()).orElse(null);
            if (user != null && TYPE_ADMIN == user.getType()) {
                result = user;
            } else {
                result = null;
            }
        } else {
            result = null;
        }
        return result;
    }

    /** Extracts the token from a Bearer Authorization header. */
    public static String bearerToken(String authorization) {
        String result = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            result = authorization.substring("Bearer ".length()).trim();
        }
        return result;
    }

    /** Returns SHA-256(text) as lowercase hex. */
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
