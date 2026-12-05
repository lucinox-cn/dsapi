package com.dsapi.controller;

import com.dsapi.config.DeepSeekProperties;
import com.dsapi.dto.ApiResponse;
import com.dsapi.dto.BrowserVisibilityRequest;
import com.dsapi.dto.CaptchaSubmitRequest;
import com.dsapi.dto.DeepSeekDiagView;
import com.dsapi.dto.DeepSeekLoginResponse;
import com.dsapi.dto.DeepSeekScheme1Request;
import com.dsapi.dto.DeepSeekScheme2SaveRequest;
import com.dsapi.dto.DeepSeekStorageImportRequest;
import com.dsapi.dto.DeepSeekWaitRequest;
import com.dsapi.service.DeepSeekLoginService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * DeepSeek 接口设置（超管）。
 */
@RestController
@RequestMapping("/api/deepseek")
public class DeepSeekController {

    private final DeepSeekLoginService deepSeekLoginService;
    private final DeepSeekProperties deepSeekProperties;

    public DeepSeekController(DeepSeekLoginService deepSeekLoginService, DeepSeekProperties deepSeekProperties) {
        this.deepSeekLoginService = deepSeekLoginService;
        this.deepSeekProperties = deepSeekProperties;
    }

    @GetMapping("/status")
    public ApiResponse<DeepSeekLoginResponse> status() {
        return ApiResponse.ok(deepSeekLoginService.status());
    }

    @PostMapping("/login/scheme1")
    public ApiResponse<DeepSeekLoginResponse> scheme1(@RequestBody DeepSeekScheme1Request request) {
        return ApiResponse.ok(deepSeekLoginService.loginScheme1(request));
    }

    @PostMapping("/login/scheme1/wait")
    public ApiResponse<DeepSeekLoginResponse> scheme1Wait(@RequestBody DeepSeekWaitRequest request) {
        return ApiResponse.ok(deepSeekLoginService.waitScheme1(request));
    }

    @PostMapping("/login/captcha")
    public ApiResponse<DeepSeekLoginResponse> captcha(@RequestBody CaptchaSubmitRequest request) {
        return ApiResponse.ok(deepSeekLoginService.submitCaptcha(request));
    }

    @PostMapping("/login/scheme2/start")
    public ApiResponse<DeepSeekLoginResponse> scheme2Start() {
        return ApiResponse.ok(deepSeekLoginService.startScheme2());
    }

    @GetMapping("/login/scheme2/status")
    public ApiResponse<DeepSeekLoginResponse> scheme2Status(@RequestParam("jobId") String jobId) {
        return ApiResponse.ok(deepSeekLoginService.scheme2Status(jobId));
    }

    @PostMapping("/login/scheme2/confirm")
    public ApiResponse<DeepSeekLoginResponse> scheme2Confirm(@RequestBody DeepSeekWaitRequest request) {
        return ApiResponse.ok(deepSeekLoginService.confirmScheme2(request));
    }

    @PostMapping("/login/scheme2")
    public ApiResponse<DeepSeekLoginResponse> scheme2(@RequestBody DeepSeekScheme2SaveRequest request) {
        return ApiResponse.ok(deepSeekLoginService.saveScheme2(request));
    }

    /**
     * 粘贴导入 deepseek-storage.json（非上传文件）。
     */
    @PostMapping("/login/storage-state")
    public ApiResponse<DeepSeekLoginResponse> importStorageState(@RequestBody DeepSeekStorageImportRequest request) {
        return ApiResponse.ok(deepSeekLoginService.importStorageState(request));
    }

    @GetMapping("/login/diagnostics")
    public ApiResponse<List<DeepSeekDiagView>> diagnostics() {
        return ApiResponse.ok(deepSeekLoginService.diagnostics());
    }

    @GetMapping("/scheme2/url")
    public ApiResponse<Map<String, String>> scheme2Url() {
        return ApiResponse.ok(Map.of(
                "signInUrl", deepSeekProperties.getSignInUrl(),
                "chatUrl", deepSeekProperties.getChatUrl()
        ));
    }

    @PostMapping("/browser/visibility")
    public ApiResponse<DeepSeekLoginResponse> browserVisibility(@RequestBody BrowserVisibilityRequest request) {
        if (request.getVisible() == null) {
            return ApiResponse.fail(com.dsapi.constant.ErrorCodes.PARAM_INVALID, "visible 不能为空");
        }
        return ApiResponse.ok(deepSeekLoginService.setBrowserVisible(Boolean.TRUE.equals(request.getVisible())));
    }
}
