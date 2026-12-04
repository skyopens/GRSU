package com.grsu.grsu_graduation.config;

import com.grsu.grsu_graduation.entity.Clip;
import com.grsu.grsu_graduation.repository.ClipRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.File;

/**
 * 启动时将 client/data_raw/data_clip/clip.json 的明文视频列表写入 SQLite。
 * 仅在 clip_video 为空时执行，数组顺序写入 sort_order，重启不会重复导入。
 */
@Component
public class ClipSeedRunner implements CommandLineRunner {
    private static final Logger LOG = LoggerFactory.getLogger(ClipSeedRunner.class);

    private final ClipRepository repository;
    private final ObjectMapper mapper;
    private final String seedFile;

    public ClipSeedRunner(
        ClipRepository repository,
        ObjectMapper mapper,
        @Value("${clip.seed-file}") String seedFile
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.seedFile = seedFile;
    }

    @Override
    @Transactional
    public void run(String... args) {
        File file = new File(seedFile);

        if (repository.count() > 0) {
            LOG.info("[clip-seed] 库里已有数据，跳过");
        } else if (!file.isFile()) {
            LOG.warn("[clip-seed] 跳过：找不到 {}", file.getAbsolutePath());
        } else {
            JsonNode clips = mapper.readTree(file);
            int order = 0;
            int count = 0;

            for (JsonNode clip : clips) {
                repository.save(new Clip(clip.get("category").asString(), order++, mapper.writeValueAsString(clip)));
                count++;
            }

            LOG.info("[clip-seed] 完成：{} 条视频", count);
        }
    }
}