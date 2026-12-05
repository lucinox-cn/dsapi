package com.dsapi.dto;

/**
 * 超管一键清空历史结果。
 */
public class ClearHistoryResult {

    private int conversationCount;
    private int messageCount;
    private int tabCount;

    public ClearHistoryResult() {
    }

    public ClearHistoryResult(int conversationCount, int messageCount, int tabCount) {
        this.conversationCount = conversationCount;
        this.messageCount = messageCount;
        this.tabCount = tabCount;
    }

    public int getConversationCount() {
        return conversationCount;
    }

    public void setConversationCount(int conversationCount) {
        this.conversationCount = conversationCount;
    }

    public int getMessageCount() {
        return messageCount;
    }

    public void setMessageCount(int messageCount) {
        this.messageCount = messageCount;
    }

    public int getTabCount() {
        return tabCount;
    }

    public void setTabCount(int tabCount) {
        this.tabCount = tabCount;
    }
}
