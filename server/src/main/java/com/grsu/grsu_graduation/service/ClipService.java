package com.grsu.grsu_graduation.service;

import com.grsu.grsu_graduation.dto.ClipRequest;
import com.grsu.grsu_graduation.entity.Clip;
import com.grsu.grsu_graduation.repository.ClipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.time.LocalDateTime;

@Service
public class ClipService {
    private final ClipRepository repository;
    private final ObjectMapper mapper;

    public ClipService(ClipRepository repository, ObjectMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public Clip findActive(Long id) {
        return repository.findByIdAndIsDeletedFalse(id).orElse(null);
    }

    @Transactional
    public Clip create(ClipRequest request) {
        Clip result = null;
        if (validSource(request)) {
            ObjectNode node = JsonNodeFactory.instance.objectNode();
            writeFields(node, request);
            Clip last = repository.findTopByOrderBySortOrderDesc().orElse(null);
            int nextOrder;
            if (last != null) {
                nextOrder = last.getSortOrder() + 1;
            } else {
                nextOrder = 0;
            }
            Clip row = new Clip(request.getCategory(), nextOrder, mapper.writeValueAsString(node));
            row.setIsDeleted(false);
            result = repository.save(row);
        }
        return result;
    }

    @Transactional
    public Clip update(Clip row, ClipRequest request) {
        Clip result = null;
        if (validSource(request)) {
            ObjectNode node = JsonNodeFactory.instance.objectNode();
            writeFields(node, request);
            row.setCategory(request.getCategory());
            row.setPayload(mapper.writeValueAsString(node));
            row.setUpdatedAt(LocalDateTime.now());
            result = repository.save(row);
        }
        return result;
    }

    @Transactional
    public void softDelete(Clip row) {
        row.setIsDeleted(true);
        repository.save(row);
    }

    private void writeFields(ObjectNode node, ClipRequest request) {
        node.put("category", request.getCategory());
        node.set("title", mapper.valueToTree(request.getTitle()));
        node.set("desc", mapper.valueToTree(request.getDesc()));
        node.put("platform", request.getPlatform());
        node.put("src", request.getSrc());
        node.put("poster", request.getPoster());
    }

    private boolean validSource(ClipRequest request) {
        boolean result;
        if ("youtube".equals(request.getPlatform())) {
            result = request.getSrc().matches(".*(v=|youtu\\.be/|embed/)[\\w-]{11}.*");
        } else {
            result = request.getSrc().matches(".*BV[0-9A-Za-z]{10}.*");
        }
        return result;
    }
}