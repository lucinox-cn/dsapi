package com.dsapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Web 聊天发送请求。
 */
public class ChatSendRequest {

    @NotNull(message = "conversationId 不能为空")
    private Long conversationId;

    @NotBlank(message = "content 不能为空")
    private String content;

    private Boolean deepThinking;
    private Boolean smartSearch;

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Boolean getDeepThinking() {
        return deepThinking;
    }

    public void setDeepThinking(Boolean deepThinking) {
        this.deepThinking = deepThinking;
    }

    public Boolean getSmartSearch() {
        return smartSearch;
    }

    public void setSmartSearch(Boolean smartSearch) {
        this.smartSearch = smartSearch;
    }
}
