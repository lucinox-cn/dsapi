package com.dsapi.dto;

/**
 * 方案1等待验证 / 方案2确认请求。
 */
public class DeepSeekWaitRequest {

    private String sessionToken;
    private String jobId;
    private Long timeoutMs;

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public Long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
}
