package com.dsapi.deepseek;

import com.dsapi.dto.SwitchState;

import java.util.function.Consumer;

/**
 * DeepSeek 浏览器代理网关。
 */
public interface DeepSeekGateway {

    /**
     * 方案1：自动切密码登录并填入账号密码；人机验证在有头窗口由用户完成。
     */
    LoginResult loginScheme1(String account, String password, boolean headed);

    /**
     * 等待方案1用户在浏览器完成验证/登录。
     */
    LoginResult waitScheme1Login(String sessionToken, long timeoutMs);

    /**
     * 兼容旧坐标验证（降级）。
     */
    LoginResult submitCaptcha(String sessionToken, int clickX, int clickY);

    void activateSessionPayload(String sessionPayload, int scheme);

    boolean isReady();

    /**
     * 发送消息；通过 onDelta 推送增量；返回 chatId 与最终全文。
     */
    SendResult sendMessage(String deepseekChatId, String content, boolean deepThinking, boolean smartSearch,
                           Consumer<String> onDelta);

    String openNewChat();

    void syncSwitches(String deepseekChatId, boolean deepThinking, boolean smartSearch);

    /**
     * 只读检测网页深度思考/智能搜索当前态，不点击。
     */
    SwitchState readSwitches();

    final class LoginResult {
        private final String status;
        private final String message;
        private final String captchaImageBase64;
        private final String sessionToken;
        private final String sessionPayload;
        private final String stage;
        private final String pageUrl;
        private final String diagnosticHint;

        public LoginResult(String status, String message, String captchaImageBase64,
                           String sessionToken, String sessionPayload) {
            this(status, message, captchaImageBase64, sessionToken, sessionPayload, null, null, null);
        }

        public LoginResult(String status, String message, String captchaImageBase64,
                           String sessionToken, String sessionPayload,
                           String stage, String pageUrl, String diagnosticHint) {
            this.status = status;
            this.message = message;
            this.captchaImageBase64 = captchaImageBase64;
            this.sessionToken = sessionToken;
            this.sessionPayload = sessionPayload;
            this.stage = stage;
            this.pageUrl = pageUrl;
            this.diagnosticHint = diagnosticHint;
        }

        public String getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }

        public String getCaptchaImageBase64() {
            return captchaImageBase64;
        }

        public String getSessionToken() {
            return sessionToken;
        }

        public String getSessionPayload() {
            return sessionPayload;
        }

        public String getStage() {
            return stage;
        }

        public String getPageUrl() {
            return pageUrl;
        }

        public String getDiagnosticHint() {
            return diagnosticHint;
        }
    }
}
