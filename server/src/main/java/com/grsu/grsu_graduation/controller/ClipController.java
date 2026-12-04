package com.grsu.grsu_graduation.controller;

import com.grsu.grsu_graduation.common.ApisResponse;
import com.grsu.grsu_graduation.common.QuerySupport;
import com.grsu.grsu_graduation.common.StatusCode;
import com.grsu.grsu_graduation.dto.ClipQuery;
import com.grsu.grsu_graduation.dto.ClipRequest;
import com.grsu.grsu_graduation.entity.Clip;
import com.grsu.grsu_graduation.repository.ClipRepository;
import com.grsu.grsu_graduation.service.ClipService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

/*
    The clip list is returned as plain JSON, not as a ciphertext envelope: the payload is parsed and flattened
    so the frontend receives one object per clip instead of the raw payload string.
*/
@RestController
@RequestMapping("/apis/clips")
public class ClipController {
    private final ClipRepository repository;
    private final ClipService clipService;
    private final ObjectMapper mapper;

    public ClipController(ClipRepository repository, ClipService clipService, ObjectMapper mapper) {
        this.repository = repository;
        this.clipService = clipService;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<ApisResponse<Object>> getClips(ClipQuery queries) {
        String namePath = "$.title." + QuerySupport.resolveLang(queries.getLang());
        String kw = QuerySupport.likeKeyword(queries.getSearch());
        List<Clip> rows = repository.findList(queries.getCategory(), namePath, kw);
        ResponseEntity<ApisResponse<Object>> result = ResponseEntity.ok(
            new ApisResponse<>(StatusCode.OKAY, flatten(rows))
        );

        return result;
    }

    @PostMapping
    public ResponseEntity<ApisResponse<Object>> createClip(@Valid @RequestBody ClipRequest request) {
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
    public ResponseEntity<ApisResponse<Object>> updateClip(@Valid @RequestBody ClipRequest request) {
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

    @DeleteMapping
    public ResponseEntity<ApisResponse<Object>> deleteClip(@RequestParam("id") Long id) {
        ResponseEntity<ApisResponse<Object>> result;
        Clip row = clipService.findActive(id);
        if (row == null) {
            result = notFound("qt.failures.clip_not_found");
        } else {
            clipService.softDelete(row);
            result = ResponseEntity.ok(new ApisResponse<>(StatusCode.OKAY, "qt.failures.delete_success"));
        }
        return result;
    }

    // Only return the fields used by the page, without passing through old payload keys.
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
