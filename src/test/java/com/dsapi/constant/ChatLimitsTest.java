package com.dsapi.constant;

import com.dsapi.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 网页输入长度常量。
 */
class ChatLimitsTest {

    // 场景：204000 | 预期：通过
    @Test
    void should_pass_at_max() {
        assertDoesNotThrow(() ->
                ChatLimits.requireWithinLimit("x".repeat(ChatLimits.MAX_WEB_INPUT_CHARS), "question"));
    }

    // 场景：204001 | 预期：400
    @Test
    void should_fail_over_max() {
        BusinessException ex = assertThrows(BusinessException.class, () ->
                ChatLimits.requireWithinLimit("x".repeat(ChatLimits.MAX_WEB_INPUT_CHARS + 1), "question"));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
    }
}
