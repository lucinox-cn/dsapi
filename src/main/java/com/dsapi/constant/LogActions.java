package com.dsapi.constant;

/**
 * 操作日志动作与删除标记。
 */
public final class LogActions {

    public static final String CREATE = "CREATE";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";

    public static final int DELETE_FLAG_NORMAL = 0;
    public static final int DELETE_FLAG_DELETED = 1;

    public static final String BIZ_USER = "sys_user";
    public static final String BIZ_API_KEY = "biz_api_key";
    public static final String BIZ_CONFIG = "sys_config";
    public static final String BIZ_CONVERSATION = "biz_conversation";
    public static final String BIZ_DEEPSEEK_SESSION = "biz_deepseek_session";
    public static final String BIZ_API_STICKY_CHAT = "biz_api_sticky_chat";

    private LogActions() {
    }
}
