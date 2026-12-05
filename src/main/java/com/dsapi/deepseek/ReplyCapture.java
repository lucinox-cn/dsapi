package com.dsapi.deepseek;

import com.microsoft.playwright.Page;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 回复采集编排：生成结束后定稿；剥离标题前缀；拒绝标题+残片。
 */
public class ReplyCapture {

    private static final Logger log = LoggerFactory.getLogger(ReplyCapture.class);
    /** 标题后残片过短则视为不可信（字符数） */
    public static final int TITLE_FRAGMENT_MAX_SUFFIX = 16;

    private final AssistantMessageLocator locator;
    private final NetworkReplyAccumulator network;

    public ReplyCapture(Page page) {
        this.locator = new AssistantMessageLocator(page);
        this.network = new NetworkReplyAccumulator(page);
    }

    public void start() {
        network.start();
    }

    public void stop() {
        network.stop();
    }

    public boolean networkEnded() {
        return network.ended();
    }

    public String networkText() {
        return network.text();
    }

    public String readDomAssistantText() {
        return locator.readLastAssistantBody();
    }

    public String readChatTitle() {
        return locator.readChatTitleIfAny();
    }

    public boolean hasPlausibleNetworkText(String title, String userMsg) {
        return isReliableFinal(network.text(), title, userMsg, true);
    }

    /**
     * 定稿：网络/DOM/累计增量择优，并剥离标题。
     */
    public String resolveFinalText(String beforeDom, String accumulatedDelta, String userMsg) {
        String title = locator.readChatTitleIfAny();
        String net = stripTitlePrefix(network.text(), title, userMsg);
        String domRaw = locator.readLastAssistantBody();
        String dom = stripTitlePrefix(extractNewAssistant(beforeDom, domRaw), title, userMsg);
        String acc = stripTitlePrefix(accumulatedDelta, title, userMsg);

        String best = pickBest(net, dom, acc, title, userMsg);
        if (best == null) {
            return "";
        }
        return stripTitlePrefix(best, title, userMsg).trim();
    }

    private String pickBest(String net, String dom, String acc, String title, String userMsg) {
        boolean netOk = isReliableFinal(net, title, userMsg, true);
        boolean domOk = isReliableFinal(dom, title, userMsg, true);
        boolean accOk = isReliableFinal(acc, title, userMsg, true);

        if (netOk && domOk) {
            if (dom.length() > net.length() + 8) {
                log.info("Prefer longer DOM over network: net={} dom={}", net.length(), dom.length());
                return dom;
            }
            return net;
        }
        if (domOk) {
            return dom;
        }
        if (netOk) {
            return net;
        }
        if (accOk) {
            return acc;
        }
        // 退而求其次：取最长非空（仍可能被上层 isReliableFinal 拒绝）
        String longest = "";
        for (String s : new String[]{dom, net, acc}) {
            if (s != null && s.trim().length() > longest.length()) {
                longest = s.trim();
            }
        }
        return longest;
    }

    static String extractNewAssistant(String beforeDom, String dom) {
        if (dom == null) {
            return "";
        }
        if (beforeDom != null && !beforeDom.isBlank() && dom.startsWith(beforeDom) && dom.length() > beforeDom.length()) {
            return dom.substring(beforeDom.length()).trim();
        }
        if (beforeDom != null && beforeDom.equals(dom)) {
            return "";
        }
        return dom.trim();
    }

    /**
     * 剥离会话标题 / 用户问题截断标题前缀。
     */
    public static String stripTitlePrefix(String text, String title, String userMsg) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String t = text.trim();
        for (String prefix : titleCandidates(title, userMsg)) {
            if (prefix == null || prefix.isBlank()) {
                continue;
            }
            if (t.startsWith(prefix)) {
                String rest = t.substring(prefix.length()).trim();
                rest = rest.replaceFirst("^[\\s\\-—–_:：|｜]+", "");
                if (!rest.isEmpty()) {
                    t = rest;
                }
            }
        }
        return t;
    }

    private static String[] titleCandidates(String title, String userMsg) {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        if (title != null && !title.isBlank()) {
            set.add(title.trim());
        }
        if (userMsg != null && !userMsg.isBlank()) {
            String u = userMsg.trim();
            set.add(u);
            if (u.length() > 20) {
                set.add(u.substring(0, 20));
            }
            if (u.length() > 30) {
                set.add(u.substring(0, 30));
            }
        }
        return set.toArray(new String[0]);
    }

    /**
     * 可靠终态：非空、非纯标题、非「标题+短残片」。
     */
    public static boolean isReliableFinal(String text, String title, String userMsg, boolean settled) {
        if (!settled) {
            return false;
        }
        if (text == null || text.isBlank()) {
            return false;
        }
        String raw = text.trim();
        String stripped = stripTitlePrefix(raw, title, userMsg);
        if (stripped.isBlank()) {
            return false;
        }
        if (looksLikeTitleNoise(stripped, title, userMsg)) {
            return false;
        }
        // 原始文本以标题开头且去掉标题后很短 → 残片
        if (isTitlePlusShortFragment(raw, title, userMsg)) {
            return false;
        }
        return true;
    }

    public static boolean isTitlePlusShortFragment(String text, String title, String userMsg) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String raw = text.trim();
        for (String prefix : titleCandidates(title, userMsg)) {
            if (prefix == null || prefix.length() < 2) {
                continue;
            }
            if (raw.startsWith(prefix)) {
                String rest = raw.substring(prefix.length()).trim()
                        .replaceFirst("^[\\s\\-—–_:：|｜]+", "");
                if (rest.length() <= TITLE_FRAGMENT_MAX_SUFFIX) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isPlausibleAssistantBody(String text, String title, String userMsg) {
        return isReliableFinal(text, title, userMsg, true);
    }

    static boolean looksLikeTitleNoise(String text, String title, String userMsg) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String t = text.trim();
        if (title != null && !title.isBlank()) {
            String ti = title.trim();
            if (t.equals(ti)) {
                return true;
            }
            if (ti.length() >= 2 && ti.length() <= 40 && t.length() <= ti.length() + 2 && t.contains(ti)) {
                return true;
            }
        }
        if (userMsg != null && !userMsg.isBlank()) {
            String u = userMsg.trim();
            if (t.equals(u)) {
                return true;
            }
            String g20 = u.length() > 20 ? u.substring(0, 20) : u;
            String g30 = u.length() > 30 ? u.substring(0, 30) : u;
            if (t.equals(g20) || t.equals(g30)) {
                return true;
            }
        }
        return false;
    }
}
