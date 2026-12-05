package com.dsapi.dto;

/**
 * 方案1人机验证提交。
 */
public class CaptchaSubmitRequest {

    private Integer clickX;
    private Integer clickY;
    private String sessionToken;

    public Integer getClickX() {
        return clickX;
    }

    public void setClickX(Integer clickX) {
        this.clickX = clickX;
    }

    public Integer getClickY() {
        return clickY;
    }

    public void setClickY(Integer clickY) {
        this.clickY = clickY;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }
}
