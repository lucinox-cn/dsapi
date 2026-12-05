package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.dto.ProviderChatData;
import com.dsapi.dto.ProviderChatRequest;
import com.dsapi.dto.ProviderOpenAiChatRequest;
import com.dsapi.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OpenAI 提供商适配层测试。
 */
@ExtendWith(MockitoExtension.class)
class ProviderOpenAiServiceTest {

    @Mock
    private ProviderChatService providerChatService;

    @InjectMocks
    private ProviderOpenAiService providerOpenAiService;

    // 场景：标准 messages | 预期：取最后 user 内容并映射 completion
    @Test
    void should_map_openai_request_to_provider_and_completion() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        req.setModel("deepseek-chat");
        req.setMessages(List.of(
                msg("system", "忽略"),
                msg("user", "第一问"),
                msg("assistant", "答1"),
                msg("user", "你好")
        ));
        req.setApiKey("k1");
        req.setWebSearch(true);
        req.setHistoryMode("save");

        ProviderChatData data = new ProviderChatData();
        data.setAnswer("世界你好");
        data.setRequestId("rid9");
        data.setConversationId(1L);
        when(providerChatService.chat(any(ProviderChatRequest.class), eq("Bearer hdr")))
                .thenReturn(data);

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) providerOpenAiService.chatCompletions(req, "Bearer hdr");
        assertEquals("chatcmpl-rid9", body.get("id"));
        assertEquals("chat.completion", body.get("object"));
        assertEquals("deepseek-chat", body.get("model"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> choices = (List<Map<String, Object>>) body.get("choices");
        @SuppressWarnings("unchecked")
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        assertEquals("assistant", message.get("role"));
        assertEquals("世界你好", message.get("content"));

        ArgumentCaptor<ProviderChatRequest> cap = ArgumentCaptor.forClass(ProviderChatRequest.class);
        verify(providerChatService).chat(cap.capture(), eq("Bearer hdr"));
        assertEquals("你好", cap.getValue().getQuestion());
        assertEquals("k1", cap.getValue().getApiKey());
        assertTrue(Boolean.TRUE.equals(cap.getValue().getWebSearch()));
        assertEquals("save", cap.getValue().getHistoryMode());
    }

    // 场景：未传 historyMode | 预期：默认 save
    @Test
    void should_default_history_mode_to_save() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        req.setMessages(List.of(msg("user", "hi")));
        req.setApiKey("k");
        ProviderChatData data = new ProviderChatData();
        data.setAnswer("a");
        data.setRequestId("r");
        when(providerChatService.chat(any(), any())).thenReturn(data);

        providerOpenAiService.chatCompletions(req, null);
        ArgumentCaptor<ProviderChatRequest> cap = ArgumentCaptor.forClass(ProviderChatRequest.class);
        verify(providerChatService).chat(cap.capture(), any());
        assertEquals("save", cap.getValue().getHistoryMode());
    }

    // 场景：content 为 text 数组 | 预期：换行拼接后发送
    @Test
    void should_join_array_text_parts_as_question() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        Map<String, Object> user = new HashMap<>();
        user.put("role", "user");
        user.put("content", List.of(
                Map.of("type", "text", "text", "第一段"),
                Map.of("type", "text", "text", "第二段")
        ));
        req.setMessages(List.of(user));
        ProviderChatData data = new ProviderChatData();
        data.setAnswer("ok");
        data.setRequestId("r");
        when(providerChatService.chat(any(), any())).thenReturn(data);

        providerOpenAiService.chatCompletions(req, null);
        ArgumentCaptor<ProviderChatRequest> cap = ArgumentCaptor.forClass(ProviderChatRequest.class);
        verify(providerChatService).chat(cap.capture(), any());
        assertEquals("第一段\n第二段", cap.getValue().getQuestion());
    }

    // 场景：纯图片数组 | 预期：400
    @Test
    void should_reject_image_only_content_array() {
        Map<String, Object> user = new HashMap<>();
        user.put("role", "user");
        user.put("content", List.of(Map.of("type", "image_url", "image_url", Map.of("url", "http://x"))));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> providerOpenAiService.normalizeMessageContent(user.get("content")));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
        assertTrue(ex.getMessage().contains("图片") || ex.getMessage().contains("多模态"));
    }

    // 场景：content 非法类型 | 预期：400
    @Test
    void should_reject_invalid_content_type() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> providerOpenAiService.normalizeMessageContent(123));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
    }

    // 场景：stream=true | 预期：返回 SseEmitter（伪流式），不再 400
    @Test
    void should_return_sse_when_stream_true() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        req.setStream(true);
        req.setMessages(List.of(msg("user", "hi")));
        ProviderChatData data = new ProviderChatData();
        data.setAnswer("你好世界");
        data.setRequestId("rid");
        when(providerChatService.chat(any(), any())).thenReturn(data);

        Object result = providerOpenAiService.chatCompletions(req, null);
        assertTrue(result instanceof org.springframework.web.servlet.mvc.method.annotation.SseEmitter);
    }

    // 场景：stream=false | 预期：Map completion
    @Test
    void should_return_map_when_stream_false() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        req.setStream(false);
        req.setMessages(List.of(msg("user", "hi")));
        ProviderChatData data = new ProviderChatData();
        data.setAnswer("a");
        data.setRequestId("r");
        when(providerChatService.chat(any(), any())).thenReturn(data);

        Object result = providerOpenAiService.chatCompletions(req, null);
        assertTrue(result instanceof Map);
    }

    // 场景：messages 空 | 预期：400
    @Test
    void should_reject_empty_messages() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        req.setMessages(List.of());
        BusinessException ex = assertThrows(BusinessException.class,
                () -> providerOpenAiService.chatCompletions(req, null));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
    }

    // 场景：无 user | 预期：400
    @Test
    void should_reject_when_no_user_message() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        req.setMessages(List.of(msg("system", "sys")));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> providerOpenAiService.chatCompletions(req, null));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
        assertTrue(ex.getMessage().contains("user"));
    }

    // 场景：缺 model | 预期：默认 deepseek-chat
    @Test
    void should_default_model_when_blank() {
        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        req.setMessages(List.of(msg("user", "q")));
        ProviderChatData data = new ProviderChatData();
        data.setAnswer("a");
        data.setRequestId("r");
        when(providerChatService.chat(any(), any())).thenReturn(data);

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) providerOpenAiService.chatCompletions(req, null);
        assertEquals(ProviderOpenAiService.DEFAULT_MODEL, body.get("model"));
    }

    // 场景：extract 仅取最后 user
    @Test
    void should_extract_last_user_only() {
        List<Map<String, Object>> messages = List.of(
                msg("user", "旧"),
                msg("assistant", "中"),
                msg("user", "新问题")
        );
        assertEquals("新问题", providerOpenAiService.extractLastUserContent(messages));
    }

    // 场景：string 原样
    @Test
    void should_keep_string_content_as_is() {
        assertEquals("你好", providerOpenAiService.normalizeMessageContent("  你好  "));
    }

    private static Map<String, Object> msg(String role, String content) {
        Map<String, Object> m = new HashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }
}
