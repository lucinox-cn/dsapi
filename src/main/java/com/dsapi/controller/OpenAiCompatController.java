package com.dsapi.controller;

import com.dsapi.dto.OpenAiChatRequest;
import com.dsapi.service.OpenAiService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * OpenAI 兼容对外接口。
 */
@RestController
@RequestMapping("/v1")
public class OpenAiCompatController {

    private final OpenAiService openAiService;

    public OpenAiCompatController(OpenAiService openAiService) {
        this.openAiService = openAiService;
    }

    @PostMapping(value = "/chat/completions", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_EVENT_STREAM_VALUE})
    public Object chatCompletions(@RequestHeader(value = "Authorization", required = false) String authorization,
                                  @RequestBody OpenAiChatRequest request) {
        Object result = openAiService.chatCompletions(authorization, request);
        if (result instanceof SseEmitter) {
            return result;
        }
        return result;
    }
}
