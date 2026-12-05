package com.dsapi.deepseek;

import com.dsapi.config.DeepSeekProperties;
import com.dsapi.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * storageState 导入入参校验（不启动真实浏览器）。
 */
class StorageStateImportValidationTest {

    @TempDir
    Path tempDir;

    private PlaywrightDeepSeekGateway gateway;

    @BeforeEach
    void setUp() {
        DeepSeekProperties props = new DeepSeekProperties();
        props.setStorageStatePath(tempDir.resolve("deepseek-storage.json").toString());
        props.setHeadless(true);
        props.setChatHeadlessAfterLogin(true);
        gateway = new PlaywrightDeepSeekGateway(props, new ObjectMapper());
    }

    // 场景：空串 | 预期：400
    @Test
    void should_reject_empty_json() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> gateway.importStorageStateJson("  "));
        assertEquals("400", ex.getCode());
    }

    // 场景：Cookie 数组误贴 | 预期：400 且提示改用 Cookie 入口
    @Test
    void should_reject_cookie_array() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> gateway.importStorageStateJson("[{\"name\":\"a\",\"value\":\"b\"}]"));
        assertEquals("400", ex.getCode());
        assertTrue(ex.getMessage().contains("Cookie"));
    }

    // 场景：缺 cookies/origins | 预期：400
    @Test
    void should_reject_object_without_cookies_or_origins() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> gateway.importStorageStateJson("{\"foo\":1}"));
        assertEquals("400", ex.getCode());
        assertTrue(ex.getMessage().contains("storageState"));
    }

    // 场景：非法 JSON | 预期：400
    @Test
    void should_reject_malformed_json() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> gateway.importStorageStateJson("{not-json"));
        assertEquals("400", ex.getCode());
    }
}
