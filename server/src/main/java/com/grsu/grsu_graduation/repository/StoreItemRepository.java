package com.grsu.grsu_graduation.repository;

import com.grsu.grsu_graduation.entity.StoreItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// name和price都在payload JSON里，只能靠json_extract筛选和排序。
public interface StoreItemRepository extends JpaRepository<StoreItem, Long> {
    String FILTER = " FROM store_item WHERE sub_id = :subId AND is_deleted = FALSE"
        + " AND json_extract(payload, :namePath) LIKE :keyword ESCAPE '\\'";

    Optional<StoreItem> findByIdAndIsDeletedFalse(Long id);

    // 软删除的行仍占着原sort_order，新增时不能复用这些序号，所以这里不过滤is_deleted。
    Optional<StoreItem> findTopBySubIdOrderBySortOrderDesc(Long subId);

    @Query(value = "SELECT *" + FILTER + " ORDER BY sort_order ASC" + " LIMIT :size OFFSET :offset", nativeQuery = true)
    List<StoreItem> findPageDefault(
        @Param("subId") Long subId,
        @Param("namePath") String namePath,
        @Param("keyword") String keyword,
        @Param("size") int size,
        @Param("offset") int offset
    );

    @Query(
        value = "SELECT *" + FILTER
            + " ORDER BY json_extract(payload, :namePath) ASC, sort_order ASC"
            + " LIMIT :size OFFSET :offset",
        nativeQuery = true
    )
    List<StoreItem> findPageByName(
        @Param("subId") Long subId,
        @Param("namePath") String namePath,
        @Param("keyword") String keyword,
        @Param("size") int size,
        @Param("offset") int offset
    );

    @Query(
        value = "SELECT *" + FILTER
            + " ORDER BY CAST(json_extract(payload, '$.price_normal') AS REAL) ASC, sort_order ASC"
            + " LIMIT :size OFFSET :offset",
        nativeQuery = true
    )
    List<StoreItem> findPageByPriceAsc(
        @Param("subId") Long subId,
        @Param("namePath") String namePath,
        @Param("keyword") String keyword,
        @Param("size") int size,
        @Param("offset") int offset
    );

    @Query(
        value = "SELECT *" + FILTER
            + " ORDER BY CAST(json_extract(payload, '$.price_normal') AS REAL) DESC, sort_order ASC"
            + " LIMIT :size OFFSET :offset",
        nativeQuery = true
    )
    List<StoreItem> findPageByPriceDesc(
        @Param("subId") Long subId,
        @Param("namePath") String namePath,
        @Param("keyword") String keyword,
        @Param("size") int size,
        @Param("offset") int offset
    );

    // total是命中筛选条件的条数，不是分类下的总行数。
    @Query(value = "SELECT COUNT(*)" + FILTER, nativeQuery = true)
    long countPage(@Param("subId") Long subId, @Param("namePath") String namePath, @Param("keyword") String keyword);
}