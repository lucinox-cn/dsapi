package com.dsapi.constant;

/**
 * 业务错误码常量。
 */
public final class ErrorCodes {

    public static final String SUCCESS = "0";
    public static final String PARAM_INVALID = "400";
    public static final String UNAUTHORIZED = "401";
    public static final String INSUFFICIENT_BALANCE = "402";
    public static final String FORBIDDEN = "403";
    public static final String NOT_FOUND = "404";
    public static final String DUPLICATE = "409";
    public static final String SYSTEM_ERROR = "500";
    public static final String DEEPSEEK_NOT_READY = "503";
    /** 已登录但聊天页未就绪 / 找不到输入框 */
    public static final String CHAT_NOT_READY = "5031";
    public static final String CHAT_INPUT_NOT_FOUND = "5032";
    public static final String REPLY_CAPTURE_EMPTY = "5033";
    public static final String HEADLESS_SWITCH_FAILED = "5034";

    private ErrorCodes() {
    }
}
