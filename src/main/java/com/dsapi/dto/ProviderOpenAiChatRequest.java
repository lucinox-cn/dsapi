package com.dsapi.dto;

import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容的提供商问答请求：标准字段 + provider 扩展（apiKey/webSearch/historyMode）。
 * <p>messages[].content 可为 String 或 OpenAI 数组（多段 text）。
 */
public class ProviderOpenAiChatRequest {

    private String model;
    /** 每条 message 的 value 可为 String / List / 其它；content 由 Service 归一化 */
    private List<Map<String, Object>> messages;
    private Boolean stream;

    /** Body 优先 API Key（与 /v1/provider/chat 一致） */
    private String apiKey;
    private Boolean webSearch;
    /** none | save，默认 none */
    private String historyMode;

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<Map<String, Object>> getMessages() {
        return messages;
    }

    public void setMessages(List<Map<String, Object>> messages) {
        this.messages = messages;
    }

    public Boolean getStream() {
        return stream;
    }

    public void setStream(Boolean stream) {
        this.stream = stream;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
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
}
