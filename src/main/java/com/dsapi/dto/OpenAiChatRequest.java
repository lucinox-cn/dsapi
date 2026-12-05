package com.dsapi.dto;

import java.util.List;
import java.util.Map;

/**
 * OpenAI 风格聊天请求。
 */
public class OpenAiChatRequest {

    private String model;
    private List<Map<String, String>> messages;
    private Boolean stream;

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<Map<String, String>> getMessages() {
        return messages;
    }

    public void setMessages(List<Map<String, String>> messages) {
        this.messages = messages;
    }

    public Boolean getStream() {
        return stream;
    }

    public void setStream(Boolean stream) {
        this.stream = stream;
    }
}
