package com.dsapi.dto;

/**
 * 会话视图。
 */
public class ConversationView {

    private Long id;
    private String title;
    private Boolean deepThinking;
    private Boolean smartSearch;
    private String createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}
