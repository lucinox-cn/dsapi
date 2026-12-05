package com.dsapi.controller;

import com.dsapi.dto.ApiResponse;
import com.dsapi.dto.ConfigView;
import com.dsapi.dto.UpdateConfigRequest;
import com.dsapi.service.ConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 全局配置接口。
 */
@RestController
@RequestMapping("/api/config")
public class ConfigController {

    private final ConfigService configService;

    public ConfigController(ConfigService configService) {
        this.configService = configService;
    }

    @GetMapping
    public ApiResponse<ConfigView> get() {
        return ApiResponse.ok(configService.getConfig());
    }

    @PutMapping
    public ApiResponse<ConfigView> update(@Valid @RequestBody UpdateConfigRequest request) {
        return ApiResponse.ok(configService.updateConfig(request));
    }
}
