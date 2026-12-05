package com.dsapi.enums;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.exception.BusinessException;

/**
 * 对外提供商接口历史模式。
 */
public enum HistoryMode {

    NONE("none"),
    SAVE("save");

    private final String code;

    HistoryMode(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static HistoryMode from(String raw) {
        if (raw == null || raw.isBlank()) {
            return NONE;
        }
        String v = raw.trim().toLowerCase();
        for (HistoryMode m : values()) {
            if (m.code.equals(v)) {
                return m;
            }
        }
        throw new BusinessException(ErrorCodes.PARAM_INVALID, "historyMode 仅支持 none 或 save");
    }
}
