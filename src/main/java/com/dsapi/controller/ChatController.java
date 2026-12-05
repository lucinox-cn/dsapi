package com.dsapi.controller;

import com.dsapi.dto.ApiResponse;
import com.dsapi.dto.ChatSendRequest;
import com.dsapi.dto.ClearHistoryRequest;
import com.dsapi.dto.ClearHistoryResult;
import com.dsapi.dto.ConversationView;
import com.dsapi.dto.CreateConversationRequest;
import com.dsapi.dto.MessageView;
import com.dsapi.dto.SwitchRequest;
import com.dsapi.dto.SwitchState;
import com.dsapi.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * Web 聊天接口。
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ConversationView>> listConversations() {
        return ApiResponse.ok(chatService.listMine());
    }

    @PostMapping("/conversations")
    public ApiResponse<ConversationView> create(@RequestBody(required = false) CreateConversationRequest request) {
        if (request == null) {
            request = new CreateConversationRequest();
        }
        return ApiResponse.ok(chatService.createConversation(request));
    }

    /**
     * 超管一键清空所有人的历史对话（逻辑删除）。
     */
    @PostMapping("/conversations/clear-all")
    public ApiResponse<ClearHistoryResult> clearAll(@RequestBody(required = false) ClearHistoryRequest request) {
        boolean confirm = request != null && Boolean.TRUE.equals(request.getConfirm());
        return ApiResponse.ok(chatService.clearAllConversations(confirm));
    }

    @GetMapping("/conversations/{id}/messages")
    public ApiResponse<List<MessageView>> messages(@PathVariable("id") Long id) {
        return ApiResponse.ok(chatService.listMessages(id));
    }

    @PutMapping("/conversations/{id}/switches")
    public ApiResponse<ConversationView> switches(@PathVariable("id") Long id,
                                                  @RequestBody SwitchRequest request) {
        return ApiResponse.ok(chatService.updateSwitches(id, request));
    }

    /**
     * 初检：读取 DeepSeek 网页开关；可选回写指定会话库字段。
     */
    @GetMapping("/switches")
    public ApiResponse<SwitchState> probeSwitches(
            @RequestParam(value = "conversationId", required = false) Long conversationId) {
        return ApiResponse.ok(chatService.probeSwitches(conversationId));
    }

    @PostMapping(value = "/completions", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter completions(@Valid @RequestBody ChatSendRequest request) {
        return chatService.sendStream(request);
    }
}
