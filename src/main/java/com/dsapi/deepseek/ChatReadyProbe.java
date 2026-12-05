package com.dsapi.deepseek;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/**
 * DeepSeek 页面「可聊天」探针与输入框定位。
 */
public final class ChatReadyProbe {

    private static final String[] INPUT_SELECTORS = {
            "textarea[placeholder*='Message']",
            "textarea[placeholder*='消息']",
            "textarea[placeholder*='输入']",
            "textarea",
            "[contenteditable='true']",
            "[role='textbox']",
            "div[class*='chat'] textarea",
            "div[class*='editor'] textarea",
            "div[class*='input'] textarea"
    };

    private ChatReadyProbe() {
    }

    public static boolean isOnSignIn(Page page) {
        if (page == null || page.isClosed()) {
            return true;
        }
        try {
            String url = page.url();
            if (url == null) {
                return true;
            }
            String lower = url.toLowerCase();
            return lower.contains("sign_in") || lower.contains("sign-in") || lower.contains("/login");
        } catch (Exception e) {
            return true;
        }
    }

    public static boolean isAuthExpired(Page page) {
        return isOnSignIn(page);
    }

    public static boolean isChatReady(Page page) {
        if (page == null || page.isClosed()) {
            return false;
        }
        if (isOnSignIn(page)) {
            return false;
        }
        return findChatInput(page) != null;
    }

    /**
     * 返回第一个可见可编辑的输入定位器；找不到返回 null。
     */
    public static Locator findChatInput(Page page) {
        if (page == null || page.isClosed()) {
            return null;
        }
        for (String sel : INPUT_SELECTORS) {
            try {
                Locator loc = page.locator(sel);
                int count = loc.count();
                for (int i = 0; i < Math.min(count, 5); i++) {
                    Locator item = loc.nth(i);
                    if (item.isVisible()) {
                        return item;
                    }
                }
            } catch (Exception ignored) {
                // try next
            }
        }
        return null;
    }
}
