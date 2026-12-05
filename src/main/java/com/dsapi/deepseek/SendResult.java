package com.dsapi.deepseek;

/**
 * 发送消息结果：会话 ID + 最终全文。
 */
public class SendResult {

    private final String chatId;
    private final String fullText;

    public SendResult(String chatId, String fullText) {
        this.chatId = chatId;
        this.fullText = fullText == null ? "" : fullText;
    }

    public String getChatId() {
        return chatId;
    }

    public String getFullText() {
        return fullText;
    }
}
