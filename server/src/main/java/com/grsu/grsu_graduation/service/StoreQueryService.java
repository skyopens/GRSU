package com.grsu.grsu_graduation.service;

import com.grsu.grsu_graduation.dto.EncryptedPayload;
import com.grsu.grsu_graduation.dto.PageDto;
import com.grsu.grsu_graduation.dto.StoreItemSaveRequest;
import com.grsu.grsu_graduation.entity.StoreItem;
import com.grsu.grsu_graduation.entity.StoreSub;
import com.grsu.grsu_graduation.repository.StoreItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

// Assembles encrypted reads and persists management writes without changing the public item JSON shape.
@Service
public class StoreQueryService {
    private static final int PICTURE_MAX_BYTES = 102400;

    private final StoreCipher cipher;
    private final ObjectMapper mapper;
    private final StoreItemRepository itemRepository;

    public StoreQueryService(
        StoreCipher cipher,
        ObjectMapper mapper,
        StoreItemRepository itemRepository
    ) {
        this.cipher = cipher;
        this.mapper = mapper;
        this.itemRepository = itemRepository;
    }

    /**
     * List of second-level categories. The payload holds only the title, so the key is taken from the
     * sub_key column and an empty data array is appended to match the frontend IStoreSub shape.
     */
    public EncryptedPayload encryptSubs(List<StoreSub> subs) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();

        for (StoreSub sub : subs) {
            ObjectNode node = (ObjectNode) mapper.readTree(sub.getPayload());
            node.put("key", sub.getSubKey());
            node.set("data", JsonNodeFactory.instance.arrayNode());
            array.add(node);
        }

        return cipher.encrypt(mapper.writeValueAsString(array));
    }

    /**
     * One page of items: deserialize each row -> rewrite picture from the original path to the hashed name
     * -> build {items, total} -> encrypt the whole thing.
     * Deserializing instead of string-replacing keeps this independent of the payload text format,
     * so a reformatted payload will not silently break it.
     */
    public EncryptedPayload encryptPage(List<StoreItem> items, long total) {
        List<JsonNode> nodes = new ArrayList<>(items.size());

        for (StoreItem item : items) {
            nodes.add(itemNode(item));
        }

        return cipher.encrypt(mapper.writeValueAsString(new PageDto<>(nodes, total)));
    }

    private ObjectNode itemNode(StoreItem item) {
        ObjectNode node = (ObjectNode) mapper.readTree(item.getPayload());
        JsonNode picture = node.get("picture");
        node.put("id", item.getId());
        if (picture != null && picture.isTextual() && !picture.asString().isEmpty()) {
            node.put("picture", cipher.hashPicture(picture.asString()));
        }
        return node;
    }

    public StoreItem findActive(Long id) {
        return itemRepository.findByIdAndIsDeletedFalse(id).orElse(null);
    }

    @Transactional
    public StoreItem create(StoreSub sub, StoreItemSaveRequest request) {
        StoreItem result = null;
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        writeFields(node, request);
        if (request.getPicture() != null && !request.getPicture().trim().isEmpty()
            && writePicture(node, request.getPicture())) {
            StoreItem last = itemRepository.findTopBySubIdOrderBySortOrderDesc(sub.getId()).orElse(null);
            int nextOrder;
            if (last != null) {
                nextOrder = last.getSortOrder() + 1;
            } else {
                nextOrder = 0;
            }
            StoreItem row = new StoreItem(sub.getId(), nextOrder, mapper.writeValueAsString(node));
            row.setIsDeleted(false);
            result = itemRepository.save(row);
        }
        return result;
    }

    @Transactional
    public StoreItem update(StoreItem row, StoreItemSaveRequest request) {
        StoreItem result = null;
        ObjectNode node = (ObjectNode) mapper.readTree(row.getPayload());
        writeFields(node, request);
        if (writePicture(node, request.getPicture())) {
            row.setPayload(mapper.writeValueAsString(node));
            result = itemRepository.save(row);
        }
        return result;
    }

    @Transactional
    public void softDelete(StoreItem row) {
        row.setIsDeleted(true);
        itemRepository.save(row);
    }

    private void writeFields(ObjectNode node, StoreItemSaveRequest request) {
        node.set("name", mapper.valueToTree(request.getName()));
        node.set("desc", mapper.valueToTree(request.getDesc()));
        node.put("amount", request.getAmount());
        node.put("unit", request.getUnit());
        node.put("price_normal", request.getPrice_normal());
        node.put("price_member", request.getPrice_member());
    }

    private boolean writePicture(ObjectNode node, String dataUrl) {
        boolean result = true;
        if (dataUrl != null && !dataUrl.trim().isEmpty()) {
            String stored = savePicture(dataUrl);
            if (stored == null) {
                result = false;
            } else {
                node.put("picture", stored);
            }
        }
        return result;
    }

    // Store an encrypted upload under a content-derived original path, then apply the same public path hash as seeded images.
    private String savePicture(String dataUrl) {
        String result = null;
        int comma = dataUrl.indexOf(',');
        if (comma > 0) {
            String metadata = dataUrl.substring(0, comma);
            String extension = imageExtension(metadata);
            byte[] bytes = null;
            try {
                bytes = Base64.getDecoder().decode(dataUrl.substring(comma + 1));
            } catch (IllegalArgumentException ex) {
                bytes = null;
            }
            if (extension != null && bytes != null && bytes.length <= PICTURE_MAX_BYTES) {
                String originalPath = "uploads/" + HexFormat.of().formatHex(sha256(bytes)).substring(0, 16) + extension;
                String publicPath = cipher.hashPicture(originalPath);
                Path target = Paths.get("../client/src/resources/pictures/store", publicPath);
                try {
                    Files.createDirectories(target.getParent());
                    Files.write(target, cipher.encryptBytes(bytes));
                    result = originalPath;
                } catch (IOException ex) {
                    throw new IllegalStateException("商城图片保存失败", ex);
                }
            }
        }
        return result;
    }

    private String imageExtension(String metadata) {
        String result;
        if (metadata.equals("data:image/jpeg;base64")) {
            result = ".jpg";
        } else if (metadata.equals("data:image/png;base64")) {
            result = ".png";
        } else if (metadata.equals("data:image/webp;base64")) {
            result = ".webp";
        } else if (metadata.equals("data:image/gif;base64")) {
            result = ".gif";
        } else {
            result = null;
        }
        return result;
    }

    private static byte[] sha256(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("找不到 SHA-256 算法", ex);
        }
    }
}