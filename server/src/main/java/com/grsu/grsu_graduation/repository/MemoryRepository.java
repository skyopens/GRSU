package com.grsu.grsu_graduation.repository;

import com.grsu.grsu_graduation.entity.Memory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemoryRepository extends JpaRepository<Memory, Long> {
    // 新的留言排前面
    List<Memory> findAllByIsDeletedFalseOrderByIdDesc();

    Optional<Memory> findByIdAndIsDeletedFalse(Long id);
}