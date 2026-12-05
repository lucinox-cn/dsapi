package com.dsapi.dto;

/**
 * DeepSeek 网页开关实测状态（只读，不点击）。
 */
public class SwitchState {

    private Boolean deepThinking;
    private Boolean smartSearch;
    /** 是否成功读到关键控件态（至少智能搜索可读） */
    private Boolean readable;

    public static SwitchState unreadable() {
        SwitchState s = new SwitchState();
        s.setReadable(false);
        return s;
    }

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

    public Boolean getReadable() {
        return readable;
    }

    public void setReadable(Boolean readable) {
        this.readable = readable;
    }
}
