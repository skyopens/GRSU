package com.grsu.grsu_graduation.controller;

import com.grsu.grsu_graduation.common.ApisResponse;
import com.grsu.grsu_graduation.common.StatusCode;
import com.grsu.grsu_graduation.dto.LoginRequest;
import com.grsu.grsu_graduation.dto.LoginResponse;
import com.grsu.grsu_graduation.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 提供管理员登录和登出接口；登录成功后由 AuthService 创建会话。 */
@RestController
@RequestMapping("/apis/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<ApisResponse<Object>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse login = authService.login(request.getUsername(), request.getPassword());
        ResponseEntity<ApisResponse<Object>> response;
        if (login != null) {
            response = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, login));
        } else {
            response = ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                new ApisResponse<>(StatusCode.UNAUTHORIZED, "qt.failures.login_failed")
            );
        }
        return response;
    }

    @PostMapping("/logout")
    public ResponseEntity<ApisResponse<String>> logout(
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        String result = "";
        String token = AuthService.bearerToken(authorization);
        if (token != null) {
            authService.logout(token);
            result = "logged out";
        }
        return ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, result));
    }
}
