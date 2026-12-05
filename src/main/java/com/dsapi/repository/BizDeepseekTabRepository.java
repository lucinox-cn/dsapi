package com.dsapi.repository;

import com.dsapi.entity.BizDeepseekTab;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * DeepSeek 对话标签映射数据访问。
 */
public interface BizDeepseekTabRepository extends JpaRepository<BizDeepseekTab, Long> {

    Optional<BizDeepseekTab> findByConversationIdAndDeleteFlag(Long conversationId, Integer deleteFlag);

    List<BizDeepseekTab> findByUserIdAndDeleteFlag(Long userId, Integer deleteFlag);

    List<BizDeepseekTab> findByDeleteFlag(Integer deleteFlag);
}
