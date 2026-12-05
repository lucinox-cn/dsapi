package com.dsapi.controller;

import com.dsapi.dto.ApiKeyView;
import com.dsapi.dto.ApiResponse;
import com.dsapi.dto.CreateApiKeyRequest;
import com.dsapi.service.ApiKeyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API Key 管理接口。
 */
@RestController
@RequestMapping("/api/apikeys")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @PostMapping
    public ApiResponse<ApiKeyView> create(@Valid @RequestBody CreateApiKeyRequest request) {
        return ApiResponse.ok(apiKeyService.create(request));
    }

    @GetMapping
    public ApiResponse<List<ApiKeyView>> list(@RequestParam(value = "ownerUserId", required = false) Long ownerUserId) {
        return ApiResponse.ok(apiKeyService.list(ownerUserId));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        apiKeyService.hardDelete(id);
        return ApiResponse.ok();
    }
}
