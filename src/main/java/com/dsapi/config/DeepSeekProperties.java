package com.dsapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * DeepSeek 自动化相关配置。
 */
@Component
@ConfigurationProperties(prefix = "dsapi.deepseek")
public class DeepSeekProperties {

    private String signInUrl;
    private String chatUrl;
    private boolean headless = true;
    private long timeoutMs = 60000;
    /** 登录成功后聊天改无头 */
    private boolean chatHeadlessAfterLogin = true;
    private String replyCaptureMode = "network_then_dom";
    private String storageStatePath = "data/deepseek-storage.json";
    /** 是否向前端推送 SSE delta；默认 false，仅 final 保证正确性 */
    private boolean streamDeltaEnabled = false;

    public String getSignInUrl() {
        return signInUrl;
    }

    public void setSignInUrl(String signInUrl) {
        this.signInUrl = signInUrl;
    }

    public String getChatUrl() {
        return chatUrl;
    }

    public void setChatUrl(String chatUrl) {
        this.chatUrl = chatUrl;
    }

    public boolean isHeadless() {
        return headless;
    }

    public void setHeadless(boolean headless) {
        this.headless = headless;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public boolean isChatHeadlessAfterLogin() {
        return chatHeadlessAfterLogin;
    }

    public void setChatHeadlessAfterLogin(boolean chatHeadlessAfterLogin) {
        this.chatHeadlessAfterLogin = chatHeadlessAfterLogin;
    }

    public String getReplyCaptureMode() {
        return replyCaptureMode;
    }

    public void setReplyCaptureMode(String replyCaptureMode) {
        this.replyCaptureMode = replyCaptureMode;
    }

    public String getStorageStatePath() {
        return storageStatePath;
    }

    public void setStorageStatePath(String storageStatePath) {
        this.storageStatePath = storageStatePath;
    }

    public boolean isStreamDeltaEnabled() {
        return streamDeltaEnabled;
    }

    public void setStreamDeltaEnabled(boolean streamDeltaEnabled) {
        this.streamDeltaEnabled = streamDeltaEnabled;
    }
}
