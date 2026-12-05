package com.dsapi.deepseek;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ChatReadyProbe 纯逻辑相关测试（URL 判定通过反射不可行时测阶段常量协同）。
 */
class ChatReadyProbeTest {

    // 场景：阶段常量含迁移失败 | 预期：存在 MIGRATE_FAILED / WAIT_CHAT_READY
    @Test
    void should_define_migrate_and_wait_chat_stages() {
        assertTrue(DeepSeekLoginStages.MIGRATE_FAILED.length() > 0);
        assertTrue(DeepSeekLoginStages.WAIT_CHAT_READY.length() > 0);
        assertFalse(DeepSeekLoginStages.DONE.equals(DeepSeekLoginStages.MIGRATE_FAILED));
    }
}
