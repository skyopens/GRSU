package com.grsu.grsu_graduation.controller;

import com.grsu.grsu_graduation.common.ApisResponse;
import com.grsu.grsu_graduation.common.StatusCode;
import com.grsu.grsu_graduation.dto.UserCreateRequest;
import com.grsu.grsu_graduation.dto.UserUpdateRequest;
import com.grsu.grsu_graduation.entity.User;
import com.grsu.grsu_graduation.service.AuthService;
import com.grsu.grsu_graduation.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 用户管理接口；只有超级管理员（type=0）能读写，拦截器放行 GET，所以每个方法自己校验会话。 */
@RestController
@RequestMapping("/apis/users")
public class UserController {
    private final UserService userService;
    private final AuthService authService;

    public UserController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<ApisResponse<Object>> getUsers(
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        ResponseEntity<ApisResponse<Object>> result;
        User me = currentUser(authorization);
        if (me == null) {
            result = unauthorized();
        } else if (AuthService.TYPE_OWNER != me.getType()) {
            result = forbidden();
        } else {
            result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, userService.list()));
        }
        return result;
    }

    @PostMapping
    public ResponseEntity<ApisResponse<Object>> createUser(
        @Valid @RequestBody UserCreateRequest request,
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        ResponseEntity<ApisResponse<Object>> result;
        User me = currentUser(authorization);
        if (me == null) {
            result = unauthorized();
        } else if (AuthService.TYPE_OWNER != me.getType()) {
            result = forbidden();
        } else {
            result = failureOrOkay(userService.create(request));
        }
        return result;
    }

    @PutMapping
    public ResponseEntity<ApisResponse<Object>> updateUser(
        @Valid @RequestBody UserUpdateRequest request,
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        ResponseEntity<ApisResponse<Object>> result;
        User me = currentUser(authorization);
        if (me == null) {
            result = unauthorized();
        } else if (AuthService.TYPE_OWNER != me.getType()) {
            result = forbidden();
        } else {
            result = failureOrOkay(userService.update(request));
        }
        return result;
    }

    @DeleteMapping
    public ResponseEntity<ApisResponse<Object>> deleteUser(
        @RequestParam("id") Long id,
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        ResponseEntity<ApisResponse<Object>> result;
        User me = currentUser(authorization);
        if (me == null) {
            result = unauthorized();
        } else if (AuthService.TYPE_OWNER != me.getType()) {
            result = forbidden();
        } else {
            result = failureOrOkay(userService.delete(id, me.getId()));
        }
        return result;
    }

    private User currentUser(String authorization) {
        User result = null;
        String token = AuthService.bearerToken(authorization);
        if (token != null) {
            result = authService.validate(token);
        } else {
            result = null;
        }
        return result;
    }

    private ResponseEntity<ApisResponse<Object>> failureOrOkay(String failure) {
        ResponseEntity<ApisResponse<Object>> result;
        if (failure.isEmpty()) {
            result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, ""));
        } else {
            result = ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ApisResponse<>(StatusCode.BAD_REQUEST, failure)
            );
        }
        return result;
    }

    private ResponseEntity<ApisResponse<Object>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
            new ApisResponse<>(StatusCode.UNAUTHORIZED, "qt.failures.session_expired")
        );
    }

    private ResponseEntity<ApisResponse<Object>> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
            new ApisResponse<>(StatusCode.FORBIDDEN, "qt.failures.no_permission")
        );
    }
}
