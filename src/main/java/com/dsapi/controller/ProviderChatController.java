package com.dsapi.controller;

import com.dsapi.dto.ApiResponse;
import com.dsapi.dto.ProviderChatData;
import com.dsapi.dto.ProviderChatRequest;
import com.dsapi.service.ProviderChatService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 对外模型提供商问答（仅 API Key，Body 优先）。
 * <p>始终返回 application/json，避免怪异 Accept 导致 406。
 */
@RestController
@RequestMapping("/v2/provider")
public class ProviderChatController {

    private final ProviderChatService providerChatService;

    public ProviderChatController(ProviderChatService providerChatService) {
        this.providerChatService = providerChatService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<ProviderChatData>> chat(
            @RequestBody ProviderChatRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        ApiResponse<ProviderChatData> body = ApiResponse.ok(providerChatService.chat(request, authorization));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}
