package com.dsapi.repository;

import com.dsapi.entity.BizApiKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * API Key 数据访问（硬删除）。
 */
public interface BizApiKeyRepository extends JpaRepository<BizApiKey, Long> {

    Optional<BizApiKey> findByApiKey(String apiKey);

    List<BizApiKey> findByUserIdOrderByIdDesc(Long userId);

    Optional<BizApiKey> findByIdAndUserId(Long id, Long userId);
}
