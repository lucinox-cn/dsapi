package com.dsapi.dto;

/**
 * 清空全员历史请求。
 */
public class ClearHistoryRequest {

    /** 须为 true 才执行清空 */
    private Boolean confirm;

    public Boolean getConfirm() {
        return confirm;
    }

    public void setConfirm(Boolean confirm) {
        this.confirm = confirm;
    }
}
