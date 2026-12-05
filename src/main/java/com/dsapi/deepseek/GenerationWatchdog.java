package com.dsapi.deepseek;

import com.microsoft.playwright.Page;

/**
 * 生成结束判定：禁止过早结束；文本仍像「标题+残片」时不 settle。
 */
public class GenerationWatchdog {

    private final Page page;
    private boolean sawGeneratingUi;
    private int stableRounds;
    private String lastText = "";
    private final long startMs = System.currentTimeMillis();
    private String titleHint;
    private String userMsg;

    public GenerationWatchdog(Page page) {
        this.page = page;
    }

    public void setNoiseHints(String titleHint, String userMsg) {
        this.titleHint = titleHint;
        this.userMsg = userMsg;
    }

    public void observe(String currentText) {
        if (hasStopLikeButton()) {
            sawGeneratingUi = true;
            stableRounds = 0;
        }
        String cur = currentText == null ? "" : currentText;
        if (cur.equals(lastText)) {
            stableRounds++;
        } else {
            stableRounds = 0;
            lastText = cur;
        }
    }

    public boolean isSettled(String beforeText) {
        long elapsed = System.currentTimeMillis() - startMs;
        boolean hasNewText = lastText != null && !lastText.isBlank()
                && (beforeText == null || !lastText.equals(beforeText));

        // 仍像标题残片：即使文本稳定也不结束（除非超时很长）
        if (hasNewText && ReplyCapture.isTitlePlusShortFragment(lastText, titleHint, userMsg) && elapsed < 45000) {
            return false;
        }

        if (sawGeneratingUi && !hasStopLikeButton() && elapsed > 2500) {
            // 停止按钮消失后要求文本更稳，减少偶发空采
            return stableRounds >= 4;
        }
        if (hasNewText && stableRounds >= 10 && elapsed > 4000) {
            return true;
        }
        if (!hasNewText && elapsed > 30000) {
            return true;
        }
        if (hasNewText && !sawGeneratingUi && stableRounds >= 14 && elapsed > 6000) {
            return true;
        }
        return false;
    }

    public boolean hasStopLikeButton() {
        try {
            return page.locator("button:has-text('停止')").count() > 0
                    || page.locator("button:has-text('Stop')").count() > 0
                    || page.locator("button:has-text('停止生成')").count() > 0
                    || page.locator("[aria-label*='Stop']").count() > 0
                    || page.locator("[class*='stop']").count() > 0;
        } catch (Exception e) {
            return false;
        }
    }
}
