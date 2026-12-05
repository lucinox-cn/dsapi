package com.dsapi.service;

import com.dsapi.constant.ChatLimits;
import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.dto.ProviderChatData;
import com.dsapi.dto.ProviderChatRequest;
import com.dsapi.entity.BizApiKey;
import com.dsapi.entity.BizApiStickyChat;
import com.dsapi.enums.HistoryMode;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.BizApiStickyChatRepository;
import com.dsapi.repository.BizConversationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 对外提供商问答服务测试。
 */
@ExtendWith(MockitoExtension.class)
class ProviderChatServiceTest {

    @Mock
    private ApiKeyService apiKeyService;
    @Mock
    private BillingService billingService;
    @Mock
    private ChatService chatService;
    @Mock
    private DeepSeekLoginService deepSeekLoginService;
    @Mock
    private BizApiStickyChatRepository stickyChatRepository;
    @Mock
    private BizConversationRepository conversationRepository;
    @Mock
    private OperationLogService operationLogService;

    @InjectMocks
    private ProviderChatService providerChatService;

    // 场景：Body 有 key | 预期：优先用 Body
    @Test
    void should_prefer_body_api_key_over_header() {
        ProviderChatRequest req = baseReq();
        req.setApiKey("body-key");
        BizApiKey key = key(1L, 9L, "body-key");
        when(apiKeyService.requireValidKey("body-key")).thenReturn(key);
        when(billingService.chargeOnce(9L, 1L)).thenReturn("rid1");
        when(chatService.sendForProvider(eq(9L), eq("你好"), eq(false), eq(false), isNull()))
                .thenReturn(new ChatService.ProviderSendResult("答", 100L));

        ProviderChatData data = providerChatService.chat(req, "Bearer header-key");
        assertEquals("答", data.getAnswer());
        assertEquals(100L, data.getConversationId());
        assertEquals("none", data.getHistoryMode());
        assertFalse(data.getWebSearch());
        verify(apiKeyService).requireValidKey("body-key");
        verify(apiKeyService, never()).requireValidKey("header-key");
    }

    // 场景：Body 无 key，Header 有 | 预期：用 Header
    @Test
    void should_fallback_to_authorization_header() {
        ProviderChatRequest req = baseReq();
        req.setApiKey(null);
        BizApiKey key = key(2L, 8L, "hdr");
        when(apiKeyService.requireValidKey("hdr")).thenReturn(key);
        when(billingService.chargeOnce(8L, 2L)).thenReturn("rid2");
        when(chatService.sendForProvider(eq(8L), anyString(), anyBoolean(), anyBoolean(), isNull()))
                .thenReturn(new ChatService.ProviderSendResult("ok", 2L));

        providerChatService.chat(req, "Bearer hdr");
        verify(apiKeyService).requireValidKey("hdr");
    }

    // 场景：无 key | 预期：401
    @Test
    void should_reject_when_api_key_missing() {
        ProviderChatRequest req = baseReq();
        req.setApiKey("  ");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> providerChatService.chat(req, null));
        assertEquals(ErrorCodes.UNAUTHORIZED, ex.getCode());
    }

    // 场景：question 空 | 预期：400
    @Test
    void should_reject_blank_question() {
        ProviderChatRequest req = baseReq();
        req.setQuestion("  ");
        when(apiKeyService.requireValidKey("k3")).thenReturn(key(3L, 7L, "k3"));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> providerChatService.chat(req, null));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
    }

    // 场景：超长 question | 预期：400 且不扣费、不发送
    @Test
    void should_reject_overlong_question_before_charge() {
        ProviderChatRequest req = baseReq();
        req.setApiKey("k-long");
        req.setQuestion("中".repeat(ChatLimits.MAX_WEB_INPUT_CHARS + 1));
        when(apiKeyService.requireValidKey("k-long")).thenReturn(key(5L, 5L, "k-long"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> providerChatService.chat(req, null));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
        verify(billingService, never()).chargeOnce(anyLong(), anyLong());
        verify(chatService, never()).sendForProvider(anyLong(), anyString(), anyBoolean(), anyBoolean(), any());
        verify(deepSeekLoginService, never()).ensureChatReady();
    }

    // 场景：恰好 204000 字 | 预期：通过长度校验并扣费发送
    @Test
    void should_accept_question_at_max_length() {
        ProviderChatRequest req = baseReq();
        req.setApiKey("k-max");
        String q = "中".repeat(ChatLimits.MAX_WEB_INPUT_CHARS);
        req.setQuestion(q);
        when(apiKeyService.requireValidKey("k-max")).thenReturn(key(6L, 6L, "k-max"));
        when(billingService.chargeOnce(6L, 6L)).thenReturn("rid-max");
        when(chatService.sendForProvider(eq(6L), eq(q), eq(false), eq(false), isNull()))
                .thenReturn(new ChatService.ProviderSendResult("ok", 1L));

        ProviderChatData data = providerChatService.chat(req, null);
        assertEquals("ok", data.getAnswer());
        verify(billingService).chargeOnce(6L, 6L);
    }

    // 场景：非法 historyMode | 预期：400
    @Test
    void should_reject_invalid_history_mode() {
        assertThrows(BusinessException.class, () -> HistoryMode.from("keep"));
    }

    // 场景：save 且已有粘性 | 预期：复用 conversationId
    @Test
    void should_reuse_sticky_conversation_when_save() {
        ProviderChatRequest req = baseReq();
        req.setApiKey("k3");
        req.setHistoryMode("save");
        req.setWebSearch(true);
        BizApiKey key = key(3L, 7L, "k3");
        when(apiKeyService.requireValidKey("k3")).thenReturn(key);
        when(billingService.chargeOnce(7L, 3L)).thenReturn("rid3");

        BizApiStickyChat sticky = new BizApiStickyChat();
        sticky.setId(1L);
        sticky.setApiKeyId(3L);
        sticky.setUserId(7L);
        sticky.setConversationId(55L);
        sticky.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        when(stickyChatRepository.findByApiKeyIdAndDeleteFlag(3L, LogActions.DELETE_FLAG_NORMAL))
                .thenReturn(Optional.of(sticky));
        when(conversationRepository.findByIdAndUserIdAndDeleteFlag(55L, 7L, LogActions.DELETE_FLAG_NORMAL))
                .thenReturn(Optional.of(new com.dsapi.entity.BizConversation()));
        when(chatService.sendForProvider(eq(7L), eq("你好"), eq(false), eq(true), eq(55L)))
                .thenReturn(new ChatService.ProviderSendResult("续答", 55L));

        ProviderChatData data = providerChatService.chat(req, null);
        assertEquals(55L, data.getConversationId());
        assertTrue(data.getWebSearch());
        assertEquals("save", data.getHistoryMode());
        verify(stickyChatRepository, never()).save(any());
    }

    // 场景：save 首次 | 预期：新建并绑定 sticky
    @Test
    void should_bind_sticky_on_first_save() {
        ProviderChatRequest req = baseReq();
        req.setApiKey("k4");
        req.setHistoryMode("save");
        BizApiKey key = key(4L, 6L, "k4");
        when(apiKeyService.requireValidKey("k4")).thenReturn(key);
        when(billingService.chargeOnce(6L, 4L)).thenReturn("rid4");
        when(stickyChatRepository.findByApiKeyIdAndDeleteFlag(4L, LogActions.DELETE_FLAG_NORMAL))
                .thenReturn(Optional.empty());
        when(chatService.sendForProvider(eq(6L), eq("你好"), eq(false), eq(false), isNull()))
                .thenReturn(new ChatService.ProviderSendResult("首答", 77L));
        when(stickyChatRepository.save(any(BizApiStickyChat.class))).thenAnswer(i -> {
            BizApiStickyChat s = i.getArgument(0);
            s.setId(10L);
            return s;
        });

        ProviderChatData data = providerChatService.chat(req, null);
        assertEquals(77L, data.getConversationId());
        ArgumentCaptor<BizApiStickyChat> cap = ArgumentCaptor.forClass(BizApiStickyChat.class);
        verify(stickyChatRepository).save(cap.capture());
        assertEquals(4L, cap.getValue().getApiKeyId());
        assertEquals(77L, cap.getValue().getConversationId());
    }

    private static ProviderChatRequest baseReq() {
        ProviderChatRequest req = new ProviderChatRequest();
        req.setApiKey("k3");
        req.setQuestion("你好");
        req.setWebSearch(false);
        req.setHistoryMode("none");
        return req;
    }

    private static BizApiKey key(Long id, Long userId, String raw) {
        BizApiKey k = new BizApiKey();
        k.setId(id);
        k.setUserId(userId);
        k.setApiKey(raw);
        k.setKeyName("t");
        return k;
    }
}
