package com.grsu.grsu_graduation.controller;

import com.grsu.grsu_graduation.common.ApisErrors;
import com.grsu.grsu_graduation.common.ApisResponse;
import com.grsu.grsu_graduation.common.QuerySupport;
import com.grsu.grsu_graduation.common.StatusCode;
import com.grsu.grsu_graduation.dto.ClipQuery;
import com.grsu.grsu_graduation.dto.ClipSaveRequest;
import com.grsu.grsu_graduation.entity.Clip;
import com.grsu.grsu_graduation.entity.User;
import com.grsu.grsu_graduation.repository.ClipRepository;
import com.grsu.grsu_graduation.service.AuthService;
import com.grsu.grsu_graduation.service.ClipService;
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
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.time.LocalDateTime;
import java.util.List;

/*
    视频列表直接返回明文JSON：从payload提取页面所需字段并展开为对象数组，
    不沿用商城接口的密文信封，也不把数据库中的payload字符串原样交给前端。
*/
@RestController
@RequestMapping("/apis/clips")
public class ClipController {
    private final ClipRepository repository;
    private final ClipService clipService;
    private final ObjectMapper mapper;
    private final AuthService authService;

    public ClipController(
        ClipRepository repository,
        ClipService clipService,
        ObjectMapper mapper,
        AuthService authService
    ) {
        this.repository = repository;
        this.clipService = clipService;
        this.mapper = mapper;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<ApisResponse<Object>> getClips(ClipQuery queries) {
        String namePath = "$.title." + QuerySupport.resolveLang(queries.getLang());
        String kw = QuerySupport.likeKeyword(queries.getSearch());
        List<Clip> rows = repository.findList(queries.getCategory(), namePath, kw);
        refresh(rows, queries.isRecheck());
        ResponseEntity<ApisResponse<Object>> result = ResponseEntity.ok(
            new ApisResponse<>(StatusCode.OKAY, flatten(rows))
        );

        return result;
    }

    @PostMapping
    public ResponseEntity<ApisResponse<Object>> createClip(@Valid @RequestBody ClipSaveRequest request) {
        ResponseEntity<ApisResponse<Object>> result;
        Clip saved = clipService.create(request);
        if (saved == null) {
            result = badRequest("qt.failures.clip_platform_mismatch");
        } else {
            result = ResponseEntity.status(HttpStatus.CREATED).body(new ApisResponse<>(StatusCode.OKAY, saved.getId()));
        }
        return result;
    }

    @PutMapping
    public ResponseEntity<ApisResponse<Object>> updateClip(@Valid @RequestBody ClipSaveRequest request) {
        ResponseEntity<ApisResponse<Object>> result;
        Clip row = request.getId() == null ? null : clipService.findActive(request.getId());
        if (row == null) {
            result = notFound("qt.failures.clip_not_found");
        } else {
            Clip saved = clipService.update(row, request);
            if (saved == null) {
                result = badRequest("qt.failures.clip_platform_mismatch");
            } else {
                result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, saved.getId()));
            }
        }
        return result;
    }

    // 普通用户能增能改，只有超级管理员能删
    @DeleteMapping
    public ResponseEntity<ApisResponse<Object>> deleteClip(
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
            Clip row = clipService.findActive(id);
            if (row == null) {
                result = notFound("qt.failures.clip_not_found");
            } else {
                clipService.softDelete(row);
                result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, null));
            }
        }
        return result;
    }

    // 上次检查超过340分钟才重查；recheck为true时不管时间，每条都重查。
    private void refresh(List<Clip> rows, boolean recheck) {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(340);
        for (Clip row : rows) {
            if (recheck || row.getCheckedAt() == null || row.getCheckedAt().isBefore(deadline)) {
                row.setIsProhibited(clipService.isProhibited(row));
                row.setCheckedAt(LocalDateTime.now());
                repository.save(row);
            }
        }
    }

    // 只保留视频页面使用的字段，避免把payload中已废弃的键继续暴露给前端。
    private ArrayNode flatten(List<Clip> rows) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();

        for (Clip row : rows) {
            ObjectNode payload = (ObjectNode) mapper.readTree(row.getPayload());
            ObjectNode node = JsonNodeFactory.instance.objectNode();
            node.put("id", row.getId());
            node.put("category", row.getCategory());
            node.set("title", payload.get("title"));
            node.set("desc", payload.get("desc"));
            node.put("platform", payload.get("platform").asText());
            node.put("src", payload.get("src").asText());
            node.put("poster", payload.get("poster").asText());
            node.put("prohibited", row.getIsProhibited());
            array.add(node);
        }

        return array;
    }

    private ResponseEntity<ApisResponse<Object>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApisResponse<>(StatusCode.BAD_REQUEST, message));
    }

    private ResponseEntity<ApisResponse<Object>> notFound(String message) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApisResponse<>(StatusCode.DATA_NOT_FOUND, message));
    }
}