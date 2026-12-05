package com.dsapi.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 工具类单元测试。
 */
class UtilUnitTest {

    // 场景：正常生成 | 输入：无 | 预期：长度10且字符集合法
    @Test
    void should_generate_10_char_alphanumeric_api_key() {
        String key = ApiKeyGenerator.generate();
        assertEquals(10, key.length());
        assertTrue(key.matches("^[A-Za-z0-9]{10}$"));
    }

    // 场景：掩码正常 | 输入：abcdefghij | 预期：ab****ij
    @Test
    void should_mask_api_key_keep_head2_tail2() {
        assertEquals("ab****ij", ApiKeyMasker.mask("abcdefghij"));
    }

    // 场景：过短 Key | 输入：abcd | 预期：****
    @Test
    void should_mask_short_key_as_stars() {
        assertEquals("****", ApiKeyMasker.mask("abcd"));
        assertEquals("****", ApiKeyMasker.mask(null));
    }

    // 场景：合法手机号 | 输入：13800138000 | 预期：true
    @Test
    void should_accept_11_digit_phone() {
        assertTrue(PhoneValidator.isValid("13800138000"));
    }

    // 场景：非法手机号 | 输入：位数不对 | 预期：false
    @Test
    void should_reject_invalid_phone() {
        assertFalse(PhoneValidator.isValid("1380013800"));
        assertFalse(PhoneValidator.isValid("138001380001"));
        assertFalse(PhoneValidator.isValid("1380013800a"));
        assertFalse(PhoneValidator.isValid(null));
    }
}
