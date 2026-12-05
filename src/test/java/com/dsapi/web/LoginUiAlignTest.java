package com.dsapi.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 登录页文案精简与用户名/密码对齐（静态资源验收）。
 */
class LoginUiAlignTest {

    @Test
    void should_not_contain_gateway_tagline() throws IOException {
        String html = readClasspath("static/index.html");
        assertFalse(html.contains("代理聊天与 API 网关"));
        assertFalse(html.contains("DeepSeek代理聊天与API网关"));
    }

    @Test
    void should_keep_brand_title() throws IOException {
        String html = readClasspath("static/index.html");
        assertTrue(html.contains("<h1>DSapi</h1>"));
        assertTrue(html.contains("id=\"login-view\""));
    }

    @Test
    void should_use_login_form_classes() throws IOException {
        String html = readClasspath("static/index.html");
        assertTrue(html.contains("class=\"login-form\"") || html.contains("login-form"));
        assertTrue(html.contains("login-label"));
        assertTrue(html.contains("id=\"login-username\""));
        assertTrue(html.contains("id=\"login-password\""));
    }

    @Test
    void should_define_aligned_login_inputs() throws IOException {
        String css = readClasspath("static/css/app.css");
        assertTrue(css.contains(".login-form"));
        assertTrue(css.contains(".login-form input"));
        assertTrue(css.contains("width: 100%") || css.contains("width:100%"));
    }

    private static String readClasspath(String path) throws IOException {
        try (InputStream in = LoginUiAlignTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "missing classpath resource: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
