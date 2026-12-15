package com.grsu.grsu_graduation.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

// 权限失败时的响应，几个controller共用
public final class ApisErrors {
    private ApisErrors() {
    }

    public static ResponseEntity<ApisResponse<Object>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
            new ApisResponse<>(StatusCode.UNAUTHORIZED, "qt.failures.session_expired")
        );
    }

    public static ResponseEntity<ApisResponse<Object>> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
            new ApisResponse<>(StatusCode.FORBIDDEN, "qt.failures.no_permission")
        );
    }
}