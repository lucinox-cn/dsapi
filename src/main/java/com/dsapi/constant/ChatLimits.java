package com.dsapi.constant;

import com.dsapi.exception.BusinessException;

/**
 * DeepSeek 网页编辑框单次可承载的字符上限（用户实测：204000 个中文字符）。
 * 计数按 {@link String#length()}（UTF-16 码元）。
 */
public final class ChatLimits {

    public static final int MAX_WEB_INPUT_CHARS = 204000;

    private ChatLimits() {
    }

    /**
     * 校验待送入网页的文本长度；超限抛业务异常，调用方应在扣费前调用。
     *
     * @param text      已 trim 的非空文本（空串由调用方先处理）
     * @param fieldName 错误文案中的字段名，如 question
     */
    public static void requireWithinLimit(String text, String fieldName) {
        if (text != null && text.length() > MAX_WEB_INPUT_CHARS) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID,
                    fieldName + " 长度不能超过 " + MAX_WEB_INPUT_CHARS);
        }
    }
}
