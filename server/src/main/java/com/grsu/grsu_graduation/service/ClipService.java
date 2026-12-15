package com.grsu.grsu_graduation.service;

import com.grsu.grsu_graduation.dto.ClipSaveRequest;
import com.grsu.grsu_graduation.entity.Clip;
import com.grsu.grsu_graduation.repository.ClipRepository;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.time.LocalDateTime;

@Service
public class ClipService {
    private final ClipRepository repository;
    private final ObjectMapper mapper;
    private final RestTemplate rest;

    public ClipService(ClipRepository repository, ObjectMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
        // 不设超时的话一个卡住的请求会把整个列表拖死。
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(4000);
        factory.setReadTimeout(4000);
        this.rest = new RestTemplate(factory);
    }

    public Clip findActive(Long id) {
        return repository.findByIdAndIsDeletedFalse(id).orElse(null);
    }

    @Transactional
    public Clip create(ClipSaveRequest request) {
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
    public Clip update(Clip row, ClipSaveRequest request) {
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

    // 查得到元数据说明视频还能播，只有查不到才算下架。
    public boolean isProhibited(Clip row) {
        ObjectNode payload = (ObjectNode) mapper.readTree(row.getPayload());
        boolean result;
        if ("youtube".equals(payload.get("platform").asText())) {
            result = checkYoutube(payload.get("src").asText());
        } else {
            result = checkBilibili(payload.get("src").asText());
        }
        return result;
    }

    private boolean checkYoutube(String src) {
        boolean result;
        try {
            rest.getForObject("https://www.youtube.com/oembed?format=json&url=" + src, ObjectNode.class);
            result = false;
        } catch (HttpClientErrorException e) {
            // 4xx表示视频没了
            result = true;
        } catch (RestClientException e) {
            // 超时或连不上，判断不了，先当它没下架
            result = false;
        }
        return result;
    }

    private boolean checkBilibili(String src) {
        boolean result = false;
        String bvid = findBvid(src);
        if (bvid != null) {
            try {
                String url = "https://api.bilibili.com/x/player/pagelist?bvid=" + bvid;
                ObjectNode body = rest.getForObject(url, ObjectNode.class);
                // code为0表示视频还在
                result = body.get("code").asInt() != 0;
            } catch (RestClientException e) {
                result = false;
            }
        }
        return result;
    }

    // 链接里面没有BV号就返回null（B站的BV号是BV+10位字母数字，正好12位）
    private String findBvid(String src) {
        String result = null;
        int index = src.indexOf("BV");
        if (index >= 0 && src.length() >= index + 12) {
            result = src.substring(index, index + 12);
        }
        return result;
    }

    private void writeFields(ObjectNode node, ClipSaveRequest request) {
        node.put("category", request.getCategory());
        node.set("title", mapper.valueToTree(request.getTitle()));
        node.set("desc", mapper.valueToTree(request.getDesc()));
        node.put("platform", request.getPlatform());
        node.put("src", request.getSrc());
        node.put("poster", request.getPoster());
    }

    private boolean validSource(ClipSaveRequest request) {
        boolean result;
        if ("youtube".equals(request.getPlatform())) {
            result = request.getSrc().matches(".*(v=|youtu\\.be/|embed/)[\\w-]{11}.*");
        } else {
            result = request.getSrc().matches(".*BV[0-9A-Za-z]{10}.*");
        }
        return result;
    }
}