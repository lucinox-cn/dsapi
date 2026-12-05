package com.dsapi.dto;

/**
 * 方案2：保存嵌入页登录后的会话载荷。
 */
public class DeepSeekScheme2SaveRequest {

    private String sessionPayload;

    public String getSessionPayload() {
        return sessionPayload;
    }

    public void setSessionPayload(String sessionPayload) {
        this.sessionPayload = sessionPayload;
    }
}
