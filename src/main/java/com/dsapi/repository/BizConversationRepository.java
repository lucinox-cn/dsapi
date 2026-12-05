package com.dsapi.repository;

import com.dsapi.entity.BizConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 聊天会话数据访问。
 */
public interface BizConversationRepository extends JpaRepository<BizConversation, Long> {

    List<BizConversation> findByUserIdAndDeleteFlagOrderByIdDesc(Long userId, Integer deleteFlag);

    List<BizConversation> findByUserIdAndDeleteFlagOrderByUpdateTimeDescIdDesc(Long userId, Integer deleteFlag);

    List<BizConversation> findByDeleteFlag(Integer deleteFlag);

    Optional<BizConversation> findByIdAndDeleteFlag(Long id, Integer deleteFlag);

    Optional<BizConversation> findByIdAndUserIdAndDeleteFlag(Long id, Long userId, Integer deleteFlag);
}
