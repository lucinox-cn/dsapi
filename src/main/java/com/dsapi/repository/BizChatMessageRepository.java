package com.dsapi.repository;

import com.dsapi.entity.BizChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 聊天消息数据访问。
 */
public interface BizChatMessageRepository extends JpaRepository<BizChatMessage, Long> {

    List<BizChatMessage> findByConversationIdAndDeleteFlagOrderByIdAsc(Long conversationId, Integer deleteFlag);

    List<BizChatMessage> findByDeleteFlag(Integer deleteFlag);
}
