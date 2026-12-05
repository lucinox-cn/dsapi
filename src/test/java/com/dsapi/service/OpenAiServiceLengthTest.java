package com.dsapi.service;

import com.dsapi.constant.ChatLimits;
import com.dsapi.constant.ErrorCodes;
import com.dsapi.dto.OpenAiChatRequest;
import com.dsapi.entity.BizApiKey;
import com.dsapi.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OpenAI 兼容入口：超长 content 须在扣费前拒绝。
 */
@ExtendWith(MockitoExtension.class)
class OpenAiServiceLengthTest {

    @Mock
    private ApiKeyService apiKeyService;
    @Mock
    private BillingService billingService;
    @Mock
    private ChatService chatService;
    @Mock
    private DeepSeekLoginService deepSeekLoginService;

    @InjectMocks
    private OpenAiService openAiService;

    // 场景：content 超长 | 预期：400，不扣费
    @Test
    void should_reject_overlong_content_before_charge() {
        BizApiKey key = new BizApiKey();
        key.setId(1L);
        key.setUserId(2L);
        when(apiKeyService.requireValidKey("k1")).thenReturn(key);

        OpenAiChatRequest req = new OpenAiChatRequest();
        req.setMessages(List.of(Map.of(
                "role", "user",
                "content", "a".repeat(ChatLimits.MAX_WEB_INPUT_CHARS + 1)
        )));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> openAiService.chatCompletions("Bearer k1", req));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
        verify(billingService, never()).chargeOnce(anyLong(), anyLong());
        verify(chatService, never()).sendAndCollect(anyLong(), anyString(), anyBoolean(), anyBoolean());
    }
}
