package com.dsapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * DeepSeek 登录尝试日志 log_deepseek_login。
 */
@Entity
@Table(name = "log_deepseek_login")
public class LogDeepseekLogin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "login_scheme", nullable = false)
    private Integer loginScheme;

    @Column(name = "stage_code", nullable = false)
    private String stageCode;

    @Column(name = "success_flag", nullable = false)
    private Integer successFlag = 0;

    @Column(name = "page_url")
    private String pageUrl;

    @Column(name = "error_msg")
    private String errorMsg;

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(name = "create_time", nullable = false)
    private String createTime;

    @PrePersist
    public void prePersist() {
        if (createTime == null) {
            createTime = LocalDateTime.now().format(BaseEntity.TIME_FMT);
        }
    }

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

    public String getStageCode() {
        return stageCode;
    }

    public void setStageCode(String stageCode) {
        this.stageCode = stageCode;
    }

    public Integer getSuccessFlag() {
        return successFlag;
    }

    public void setSuccessFlag(Integer successFlag) {
        this.successFlag = successFlag;
    }

    public String getPageUrl() {
        return pageUrl;
    }

    public void setPageUrl(String pageUrl) {
        this.pageUrl = pageUrl;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}
