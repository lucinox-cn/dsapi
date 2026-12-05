package com.dsapi.exception;

/**
 * 系统异常。
 */
public class SystemException extends RuntimeException {

    private final String code;

    public SystemException(String code, String message) {
        super(message);
        this.code = code;
    }

    public SystemException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
