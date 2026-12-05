package com.dsapi.dto;

/**
 * DeepSeek 登录/状态响应（含阶段诊断）。
 */
public class DeepSeekLoginResponse {

    private String loginStatus;
    private String captchaImageBase64;
    private String message;
    private String sessionToken;
    private Integer loginScheme;
    private Boolean active;
    /** 主页面是否已出现可发送的聊天输入框 */
    private Boolean chatReady;
    private String stage;
    private String pageUrl;
    private String diagnosticHint;
    private String jobId;
    private Integer browserMode;
    /** true=有头可见；false=无头 */
    private Boolean browserVisible;

    public String getLoginStatus() {
        return loginStatus;
    }

    public void setLoginStatus(String loginStatus) {
        this.loginStatus = loginStatus;
    }

    public String getCaptchaImageBase64() {
        return captchaImageBase64;
    }

    public void setCaptchaImageBase64(String captchaImageBase64) {
        this.captchaImageBase64 = captchaImageBase64;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public Integer getLoginScheme() {
        return loginScheme;
    }

    public void setLoginScheme(Integer loginScheme) {
        this.loginScheme = loginScheme;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Boolean getChatReady() {
        return chatReady;
    }

    public void setChatReady(Boolean chatReady) {
        this.chatReady = chatReady;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public String getPageUrl() {
        return pageUrl;
    }

    public void setPageUrl(String pageUrl) {
        this.pageUrl = pageUrl;
    }

    public String getDiagnosticHint() {
        return diagnosticHint;
    }

    public void setDiagnosticHint(String diagnosticHint) {
        this.diagnosticHint = diagnosticHint;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public Integer getBrowserMode() {
        return browserMode;
    }

    public void setBrowserMode(Integer browserMode) {
        this.browserMode = browserMode;
    }

    public Boolean getBrowserVisible() {
        return browserVisible;
    }

    public void setBrowserVisible(Boolean browserVisible) {
        this.browserVisible = browserVisible;
    }
}
