package com.dsapi.deepseek;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;

/**
 * 方案2 有头登录任务。
 */
public class Scheme2LoginJob {

    public static final String WAITING_USER = "WAITING_USER";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";
    public static final String CLOSED = "CLOSED";

    private final String jobId;
    private final BrowserContext context;
    private final Page page;
    private volatile String status = WAITING_USER;
    private volatile String message = "请在弹出的浏览器窗口中完成 DeepSeek 登录";
    private volatile String sessionPayload;
    private final long createdAt = System.currentTimeMillis();

    public Scheme2LoginJob(String jobId, BrowserContext context, Page page) {
        this.jobId = jobId;
        this.context = context;
        this.page = page;
    }

    public String getJobId() {
        return jobId;
    }

    public BrowserContext getContext() {
        return context;
    }

    public Page getPage() {
        return page;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSessionPayload() {
        return sessionPayload;
    }

    public void setSessionPayload(String sessionPayload) {
        this.sessionPayload = sessionPayload;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
