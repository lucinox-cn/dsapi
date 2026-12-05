package com.dsapi.dto;

/**
 * 超管：显示/隐藏 DeepSeek 浏览器窗口。
 */
public class BrowserVisibilityRequest {

    /** true=有头显示；false=无头隐藏 */
    private Boolean visible;

    public Boolean getVisible() {
        return visible;
    }

    public void setVisible(Boolean visible) {
        this.visible = visible;
    }
}
