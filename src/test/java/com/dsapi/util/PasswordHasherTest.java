package com.dsapi.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PasswordHasher 测试。
 */
class PasswordHasherTest {

    // 场景：哈希校验 | 输入：明文 | 预期：matches true，错误密码 false
    @Test
    void should_hash_and_match() {
        PasswordHasher hasher = new PasswordHasher();
        String hash = hasher.hash("123456");
        assertTrue(hasher.matches("123456", hash));
        assertFalse(hasher.matches("654321", hash));
    }
}
