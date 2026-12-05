package com.dsapi.deepseek;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 回复采集二次纠偏：标题剥离、残片拒绝、多行保留。
 */
class ReplyCaptureFixTest {

    // 场景：纯标题 | 输入：标题=正文 | 预期：不可信
    @Test
    void should_reject_title_as_assistant_body() {
        assertFalse(ReplyCapture.isReliableFinal("太阳系简介", "太阳系简介", "请介绍太阳系", true));
        assertTrue(ReplyCapture.isReliableFinal(
                "太阳系是以太阳为中心的行星系统。", "太阳系简介", "请介绍太阳系", true));
    }

    // 场景：标题+短残片 | 预期：拒绝
    @Test
    void should_reject_title_plus_short_fragment() {
        assertTrue(ReplyCapture.isTitlePlusShortFragment("太阳系简介这是开头", "太阳系简介", "请介绍太阳系"));
        assertFalse(ReplyCapture.isReliableFinal("太阳系简介这是开头", "太阳系简介", "请介绍太阳系", true));
    }

    // 场景：标题前缀+完整正文 | 预期：剥离后可信
    @Test
    void should_strip_title_prefix_and_keep_body() {
        String raw = "太阳系简介\n太阳系是以太阳为中心的恒星系统，包含八大行星。";
        String stripped = ReplyCapture.stripTitlePrefix(raw, "太阳系简介", "请介绍太阳系");
        assertTrue(stripped.startsWith("太阳系是"));
        assertTrue(ReplyCapture.isReliableFinal(raw, "太阳系简介", "请介绍太阳系", true));
        assertFalse(stripped.contains("太阳系简介\n"));
    }

    // 场景：多行正文 | 预期：换行保留且可信
    @Test
    void should_keep_multiline_body() {
        String body = "第一点说明\n第二点说明\n第三点说明";
        assertTrue(ReplyCapture.isReliableFinal(body, "三点说明", "请分三点说明", true));
        assertEquals(3, body.split("\n").length);
    }

    // 场景：用户原文回显 | 预期：拒绝
    @Test
    void should_reject_user_echo_as_body() {
        assertFalse(ReplyCapture.isReliableFinal("请介绍太阳系", null, "请介绍太阳系", true));
    }

    // 场景：合法短答 | 预期：接受
    @Test
    void should_accept_short_stable_reply() {
        assertTrue(ReplyCapture.isReliableFinal("好的", "新对话", "帮我确认一下", true));
    }

    // 场景：未 settle | 预期：不可信
    @Test
    void should_reject_when_not_settled() {
        assertFalse(ReplyCapture.isReliableFinal("完整的助手回答内容在这里", "标题", "问题", false));
    }

    @Test
    void extract_new_assistant_when_bubble_replaced() {
        assertEquals("第二轮回答全文",
                ReplyCapture.extractNewAssistant("第一轮回答", "第二轮回答全文"));
        assertEquals("增量部分",
                ReplyCapture.extractNewAssistant("前缀", "前缀增量部分"));
    }

    @Test
    void completion_url_filter() {
        assertTrue(NetworkReplyAccumulator.isCompletionUrl(
                "https://chat.deepseek.com/api/v0/chat/completion"));
        assertFalse(NetworkReplyAccumulator.isCompletionUrl(
                "https://chat.deepseek.com/api/v0/chat_session/update_chat_session_name"));
        assertFalse(NetworkReplyAccumulator.isCompletionUrl(
                "https://chat.deepseek.com/api/v0/chat/rename_title"));
    }

    @Test
    void parse_sse_accumulates_until_done_with_newlines() {
        String body = """
                data: {"choices":[{"delta":{"content":"第一行"}}]}
                data: {"choices":[{"delta":{"content":"\\n"}}]}
                data: {"choices":[{"delta":{"content":"第二行"}}]}
                data: [DONE]
                """;
        NetworkReplyAccumulator.Parsed p = NetworkReplyAccumulator.parseBody(body);
        assertEquals("第一行\n第二行", p.text);
        assertTrue(p.done);
    }
}
