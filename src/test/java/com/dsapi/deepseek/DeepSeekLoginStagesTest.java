package com.dsapi.deepseek;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 登录阶段常量测试。
 */
class DeepSeekLoginStagesTest {

    // 场景：阶段常量稳定性 | 预期：关键码不变
    @Test
    void should_keep_stage_codes_stable() {
        assertEquals("OPEN_PAGE", DeepSeekLoginStages.OPEN_PAGE);
        assertEquals("SWITCH_PASSWORD", DeepSeekLoginStages.SWITCH_PASSWORD);
        assertEquals("CAPTCHA", DeepSeekLoginStages.CAPTCHA);
        assertEquals("WAIT_USER", DeepSeekLoginStages.WAIT_USER);
        assertEquals("DONE", DeepSeekLoginStages.DONE);
        assertEquals("BLOCKED", DeepSeekLoginStages.BLOCKED);
    }
}
