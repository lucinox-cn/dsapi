package com.dsapi.dto;

/**
 * 对外提供商问答 data。
 */
public class ProviderChatData {

    private String answer;
    private Long conversationId;
    private Boolean webSearch;
    private String historyMode;
    private String requestId;

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public Boolean getWebSearch() {
        return webSearch;
    }

    public void setWebSearch(Boolean webSearch) {
        this.webSearch = webSearch;
    }

    public String getHistoryMode() {
        return historyMode;
    }

    public void setHistoryMode(String historyMode) {
        this.historyMode = historyMode;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }
}
