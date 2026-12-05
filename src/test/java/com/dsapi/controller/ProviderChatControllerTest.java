package com.dsapi.controller;

import com.dsapi.dto.ApiResponse;
import com.dsapi.dto.ProviderChatData;
import com.dsapi.dto.ProviderChatRequest;
import com.dsapi.service.ProviderChatService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

/**
 * provider/chat：强制 JSON Content-Type。
 */
@ExtendWith(MockitoExtension.class)
class ProviderChatControllerTest {

    @Mock
    private ProviderChatService providerChatService;

    @InjectMocks
    private ProviderChatController controller;

    @Test
    void should_return_application_json_content_type() {
        ProviderChatData data = new ProviderChatData();
        data.setAnswer("x");
        when(providerChatService.chat(any(), isNull())).thenReturn(data);

        ResponseEntity<ApiResponse<ProviderChatData>> resp =
                controller.chat(new ProviderChatRequest(), null);

        assertEquals(200, resp.getStatusCode().value());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(resp.getHeaders().getContentType()));
        assertEquals("0", resp.getBody().getCode());
    }
}
