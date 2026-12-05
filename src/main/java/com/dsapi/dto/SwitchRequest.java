package com.dsapi.dto;

/**
 * 开关同步请求。
 */
public class SwitchRequest {

    private Boolean deepThinking;
    private Boolean smartSearch;

    public Boolean getDeepThinking() {
        return deepThinking;
    }

    public void setDeepThinking(Boolean deepThinking) {
        this.deepThinking = deepThinking;
    }

    public Boolean getSmartSearch() {
        return smartSearch;
    }

    public void setSmartSearch(Boolean smartSearch) {
        this.smartSearch = smartSearch;
    }
}
