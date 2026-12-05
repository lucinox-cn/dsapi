package com.dsapi.dto;

/**
 * DeepSeek 方案1登录请求。
 */
public class DeepSeekScheme1Request {

    private String dsAccount;
    private String dsPassword;
    /** 默认 true：有头浏览器 */
    private Boolean headed = true;

    public String getDsAccount() {
        return dsAccount;
    }

    public void setDsAccount(String dsAccount) {
        this.dsAccount = dsAccount;
    }

    public String getDsPassword() {
        return dsPassword;
    }

    public void setDsPassword(String dsPassword) {
        this.dsPassword = dsPassword;
    }

    public Boolean getHeaded() {
        return headed;
    }

    public void setHeaded(Boolean headed) {
        this.headed = headed;
    }
}
