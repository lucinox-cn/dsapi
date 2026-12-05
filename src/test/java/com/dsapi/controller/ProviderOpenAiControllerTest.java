package com.dsapi.controller;

import com.dsapi.dto.ProviderOpenAiChatRequest;
import com.dsapi.service.ProviderOpenAiService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

/**
 * 提供商 OpenAI Controller：强制 JSON Content-Type。
 */
@ExtendWith(MockitoExtension.class)
class ProviderOpenAiControllerTest {

    @Mock
    private ProviderOpenAiService providerOpenAiService;

    @InjectMocks
    private ProviderOpenAiController controller;

    // 场景：成功响应 | 预期：Content-Type 为 application/json
    @Test
    void should_return_application_json_content_type() {
        when(providerOpenAiService.chatCompletions(any(), isNull()))
                .thenReturn(Map.of("object", "chat.completion", "choices", List.of()));

        ProviderOpenAiChatRequest req = new ProviderOpenAiChatRequest();
        Object raw = controller.chatCompletions(req, null);
        assertTrue(raw instanceof ResponseEntity);
        @SuppressWarnings("unchecked")
        ResponseEntity<Map<String, Object>> resp = (ResponseEntity<Map<String, Object>>) raw;

        assertEquals(200, resp.getStatusCode().value());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(resp.getHeaders().getContentType()));
        assertEquals("chat.completion", resp.getBody().get("object"));
    }
}
