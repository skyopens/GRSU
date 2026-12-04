package com.grsu.grsu_graduation.repository;

import com.grsu.grsu_graduation.entity.Clip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClipRepository extends JpaRepository<Clip, Long> {
    // An empty category matches every row; the title search reuses the same escaped LIKE as the store.
    String FILTER = " FROM clip_video"
        + " WHERE is_deleted = FALSE AND (:category = '' OR category = :category)"
        + " AND json_extract(payload, :namePath) LIKE :kw ESCAPE '\\'";

    Optional<Clip> findByIdAndIsDeletedFalse(Long id);

    // Deleted rows keep their old positions, so a new clip always goes after the last row.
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