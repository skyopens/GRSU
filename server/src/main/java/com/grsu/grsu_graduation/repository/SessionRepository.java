package com.grsu.grsu_graduation.repository;

import com.grsu.grsu_graduation.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {
    Optional<Session> findByTokenHash(String tokenHash);

    long deleteByExpiresAtBefore(LocalDateTime now);

    long deleteByUserId(Long userId);
}
