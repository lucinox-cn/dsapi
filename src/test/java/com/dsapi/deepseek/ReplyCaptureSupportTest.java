package com.dsapi.deepseek;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * GenerationWatchdog / SendResult 轻量单测。
 */
class ReplyCaptureSupportTest {

    @Test
    void sendResult_should_normalize_null_text() {
        SendResult r = new SendResult("c1", null);
        assertEquals("c1", r.getChatId());
        assertEquals("", r.getFullText());
    }

    @Test
    void browser_mode_constants() {
        assertEquals(0, DeepSeekLoginStages.BROWSER_HEADED_LOGIN);
        assertEquals(1, DeepSeekLoginStages.BROWSER_HEADLESS_CHAT);
        assertEquals(2, DeepSeekLoginStages.BROWSER_HEADED_CHAT);
        assertFalse(DeepSeekLoginStages.HEADLESS_SWITCH.isBlank());
    }
}
