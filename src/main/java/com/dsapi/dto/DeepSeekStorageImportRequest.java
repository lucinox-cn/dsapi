package com.dsapi.dto;

/**
 * 导入 Playwright storageState JSON（deepseek-storage.json 全文粘贴）。
 */
public class DeepSeekStorageImportRequest {

    /** deepseek-storage.json 文件全文 */
    private String storageStateJson;

    public String getStorageStateJson() {
        return storageStateJson;
    }

    public void setStorageStateJson(String storageStateJson) {
        this.storageStateJson = storageStateJson;
    }
}
