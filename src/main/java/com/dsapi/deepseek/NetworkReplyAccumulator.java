package com.dsapi.deepseek;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 网络回复累积：仅匹配 completion 流，拼接到 DONE；忽略 title/会话元数据接口。
 */
public class NetworkReplyAccumulator {

    private static final Logger log = LoggerFactory.getLogger(NetworkReplyAccumulator.class);

    private static final Pattern DELTA_CONTENT = Pattern.compile(
            "\"(?:content|delta)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern MESSAGE_CONTENT = Pattern.compile(
            "\"message\"\\s*:\\s*\\{[^}]*\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");

    private final Page page;
    private final AtomicReference<String> full = new AtomicReference<>("");
    private final AtomicBoolean ended = new AtomicBoolean(false);
    private final AtomicBoolean saw = new AtomicBoolean(false);
    private ConsumerResponseListener listener;

    public NetworkReplyAccumulator(Page page) {
        this.page = page;
    }

    public void start() {
        full.set("");
        ended.set(false);
        saw.set(false);
        listener = response -> {
            try {
                if (!isCompletionUrl(response.url())) {
                    return;
                }
                if (response.status() < 200 || response.status() >= 300) {
                    return;
                }
                String body = response.text();
                if (body == null || body.isBlank()) {
                    return;
                }
                saw.set(true);
                Parsed parsed = parseBody(body);
                if (parsed.text != null && !parsed.text.isBlank()) {
                    // 保留更长的可信正文（避免被短元数据覆盖）
                    String prev = full.get();
                    if (prev == null || prev.isBlank() || parsed.text.length() >= prev.length()) {
                        full.set(parsed.text);
                    }
                }
                if (parsed.done) {
                    ended.set(true);
                }
            } catch (Exception e) {
                log.debug("network accumulate skip: {}", e.getMessage());
            }
        };
        page.onResponse(listener);
    }

    public void stop() {
        if (listener != null) {
            try {
                page.offResponse(listener);
            } catch (Exception e) {
                log.debug("offResponse: {}", e.getMessage());
            }
            listener = null;
        }
    }

    public boolean sawTraffic() {
        return saw.get();
    }

    public boolean ended() {
        return ended.get();
    }

    public String text() {
        return full.get();
    }

    static boolean isCompletionUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        String lower = url.toLowerCase();
        if (lower.contains("title") || lower.contains("rename") || lower.contains("update_chat")
                || lower.contains("list_chat") || lower.contains("session") || lower.contains("power")
                || lower.contains("create_chat") || lower.contains("delete_chat")
                || lower.contains("history_messages") || lower.contains("user_info")) {
            return false;
        }
        return lower.contains("completion")
                || lower.contains("/chat/completion")
                || (lower.contains("/api/") && lower.contains("chat") && (lower.contains("stream") || lower.contains("talk")));
    }

    static Parsed parseBody(String body) {
        StringBuilder acc = new StringBuilder();
        boolean done = false;
        String[] lines = body.split("\n");
        boolean sseLike = false;
        for (String line : lines) {
            String trim = line.trim();
            if (trim.startsWith("data:")) {
                sseLike = true;
                trim = trim.substring(5).trim();
            }
            if (trim.isEmpty()) {
                continue;
            }
            if ("[DONE]".equals(trim)) {
                done = true;
                continue;
            }
            Matcher m = DELTA_CONTENT.matcher(trim);
            while (m.find()) {
                acc.append(unescapeJson(m.group(1)));
            }
        }
        if (acc.length() == 0) {
            Matcher msg = MESSAGE_CONTENT.matcher(body);
            if (msg.find()) {
                acc.append(unescapeJson(msg.group(1)));
            } else {
                Matcher m = DELTA_CONTENT.matcher(body);
                while (m.find()) {
                    acc.append(unescapeJson(m.group(1)));
                }
            }
        }
        // 非 SSE 完整 JSON：视为结束；SSE 有正文但无 DONE 时，Playwright 已读完整 body 也视为结束
        if (!sseLike || done || acc.length() > 0) {
            done = done || !sseLike || acc.length() > 0;
        }
        return new Parsed(acc.toString(), done);
    }

    private static String unescapeJson(String s) {
        return s.replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    static final class Parsed {
        final String text;
        final boolean done;

        Parsed(String text, boolean done) {
            this.text = text;
            this.done = done;
        }
    }

    @FunctionalInterface
    private interface ConsumerResponseListener extends java.util.function.Consumer<Response> {
    }
}
