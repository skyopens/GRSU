package com.grsu.grsu_graduation.controller;

import com.grsu.grsu_graduation.common.ApisErrors;
import com.grsu.grsu_graduation.common.ApisResponse;
import com.grsu.grsu_graduation.common.StatusCode;
import com.grsu.grsu_graduation.dto.MemoryCreateRequest;
import com.grsu.grsu_graduation.dto.MemoryResponse;
import com.grsu.grsu_graduation.entity.Memory;
import com.grsu.grsu_graduation.entity.User;
import com.grsu.grsu_graduation.repository.MemoryRepository;
import com.grsu.grsu_graduation.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

// 回忆墙：谁都能看、谁都能留言，只有超级管理员能删
@RestController
@RequestMapping("/apis/memories")
public class MemoryController {
    private final MemoryRepository repository;
    private final AuthService authService;

    public MemoryController(MemoryRepository repository, AuthService authService) {
        this.repository = repository;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<ApisResponse<Object>> getMemories() {
        List<Memory> rows = repository.findAllByIsDeletedFalseOrderByIdDesc();
        List<MemoryResponse> list = new ArrayList<>();
        for (Memory row : rows) {
            list.add(new MemoryResponse(row));
        }
        return ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, list));
    }

    // 访客没登录也能留言，所以这里不查会话
    @PostMapping
    public ResponseEntity<ApisResponse<Object>> createMemory(@Valid @RequestBody MemoryCreateRequest request) {
        Memory row = new Memory(request.getNickname(), request.getContent());
        Memory saved = repository.save(row);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApisResponse<>(StatusCode.OKAY, saved.getId()));
    }

    // 拦截器放行了整个/apis/memories，删除的权限要在这里自己查
    @DeleteMapping
    public ResponseEntity<ApisResponse<Object>> deleteMemory(
        @RequestParam("id") Long id,
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        ResponseEntity<ApisResponse<Object>> result;
        User me = authService.currentUser(authorization);
        if (me == null) {
            result = ApisErrors.unauthorized();
        } else if (AuthService.TYPE_OWNER != me.getType()) {
            result = ApisErrors.forbidden();
        } else {
            Memory row = repository.findByIdAndIsDeletedFalse(id).orElse(null);
            if (row == null) {
                result = notFound();
            } else {
                row.setIsDeleted(true);
                repository.save(row);
                result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, null));
            }
        }
        return result;
    }

    private ResponseEntity<ApisResponse<Object>> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
            new ApisResponse<>(StatusCode.DATA_NOT_FOUND, "qt.failures.memory_not_found")
        );
    }
}