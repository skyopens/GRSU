package com.grsu.grsu_graduation.repository;

import com.grsu.grsu_graduation.entity.Clip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClipRepository extends JpaRepository<Clip, Long> {
    // category 为空表示查询全部分类；标题搜索沿用商城的转义 LIKE，搜索词中的通配符按普通字符处理。
    String FILTER = " FROM clip_video"
        + " WHERE is_deleted = FALSE AND (:category = '' OR category = :category)"
        + " AND json_extract(payload, :namePath) LIKE :kw ESCAPE '\\'";

    Optional<Clip> findByIdAndIsDeletedFalse(Long id);

    // 软删除保留原排序位置；新增视频取全表最大 sort_order 的后一位，包括已删除记录。
    Optional<Clip> findTopByOrderBySortOrderDesc();

    @Query(
        value = "SELECT *" + FILTER + " ORDER BY sort_order ASC",
        nativeQuery = true
    )
    List<Clip> findList(
        @Param("category") String category,
        @Param("namePath") String namePath,
        @Param("kw") String kw
    );
}