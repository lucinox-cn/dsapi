package com.dsapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * DeepSeek 登录态表 biz_deepseek_session。
 */
@Entity
@Table(name = "biz_deepseek_session")
public class BizDeepseekSession extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 1-方案1 2-方案2 */
    @Column(name = "login_scheme", nullable = false)
    private Integer loginScheme;

    @Column(name = "session_payload", nullable = false, columnDefinition = "TEXT")
    private String sessionPayload;

    @Column(name = "is_active", nullable = false)
    private Integer isActive = 1;

    @Column(name = "last_check_time")
    private String lastCheckTime;

    @Column(name = "last_stage")
    private String lastStage;

    @Column(name = "last_error")
    private String lastError;

    /** 0-无头 1-有头 */
    @Column(name = "headed_flag")
    private Integer headedFlag = 1;

    @Column(name = "page_url")
    private String pageUrl;

    /** 0-HEADED_LOGIN 1-HEADLESS_CHAT 2-HEADED_CHAT */
    @Column(name = "browser_mode")
    private Integer browserMode = 0;

    @Column(name = "storage_state_path")
    private String storageStatePath;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getLoginScheme() {
        return loginScheme;
    }

    public void setLoginScheme(Integer loginScheme) {
        this.loginScheme = loginScheme;
    }

    public String getSessionPayload() {
        return sessionPayload;
    }

    public void setSessionPayload(String sessionPayload) {
        this.sessionPayload = sessionPayload;
    }

    public Integer getIsActive() {
        return isActive;
    }

    public void setIsActive(Integer isActive) {
        this.isActive = isActive;
    }

    public String getLastCheckTime() {
        return lastCheckTime;
    }

    public void setLastCheckTime(String lastCheckTime) {
        this.lastCheckTime = lastCheckTime;
    }

    public String getLastStage() {
        return lastStage;
    }

    public void setLastStage(String lastStage) {
        this.lastStage = lastStage;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public Integer getHeadedFlag() {
        return headedFlag;
    }

    public void setHeadedFlag(Integer headedFlag) {
        this.headedFlag = headedFlag;
    }

    public String getPageUrl() {
        return pageUrl;
    }

    public void setPageUrl(String pageUrl) {
        this.pageUrl = pageUrl;
    }

    public Integer getBrowserMode() {
        return browserMode;
    }

    public void setBrowserMode(Integer browserMode) {
        this.browserMode = browserMode;
    }

    public String getStorageStatePath() {
        return storageStatePath;
    }

    public void setStorageStatePath(String storageStatePath) {
        this.storageStatePath = storageStatePath;
    }
}
