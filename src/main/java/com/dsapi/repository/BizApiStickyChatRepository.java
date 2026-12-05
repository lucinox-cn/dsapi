package com.dsapi.repository;

import com.dsapi.entity.BizApiStickyChat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * API Key 粘性会话数据访问。
 */
public interface BizApiStickyChatRepository extends JpaRepository<BizApiStickyChat, Long> {

    Optional<BizApiStickyChat> findByApiKeyIdAndDeleteFlag(Long apiKeyId, Integer deleteFlag);
}
