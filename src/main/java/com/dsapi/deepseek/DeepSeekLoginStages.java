package com.dsapi.deepseek;

/**
 * DeepSeek 登录阶段常量。
 */
public final class DeepSeekLoginStages {

    public static final String OPEN_PAGE = "OPEN_PAGE";
    public static final String SWITCH_PASSWORD = "SWITCH_PASSWORD";
    public static final String FILL_FORM = "FILL_FORM";
    public static final String SUBMIT = "SUBMIT";
    public static final String CAPTCHA = "CAPTCHA";
    public static final String WAIT_USER = "WAIT_USER";
    public static final String WAIT_CHAT_READY = "WAIT_CHAT_READY";
    public static final String MIGRATE_FAILED = "MIGRATE_FAILED";
    public static final String HEADLESS_SWITCH = "HEADLESS_SWITCH";
    /** 粘贴导入 deepseek-storage.json（Playwright storageState） */
    public static final String STORAGE_IMPORT = "STORAGE_IMPORT";
    public static final String CAPTURE = "CAPTURE";
    public static final String DONE = "DONE";
    public static final String BLOCKED = "BLOCKED";
    public static final String FAILED = "FAILED";

    /** browser_mode: 0 登录有头 */
    public static final int BROWSER_HEADED_LOGIN = 0;
    /** 1 聊天无头 */
    public static final int BROWSER_HEADLESS_CHAT = 1;
    /** 2 聊天有头回退 */
    public static final int BROWSER_HEADED_CHAT = 2;

    private DeepSeekLoginStages() {
    }
}
