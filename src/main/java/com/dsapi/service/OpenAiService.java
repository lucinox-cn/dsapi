package com.dsapi.service;

import com.dsapi.constant.ChatLimits;
import com.dsapi.constant.ErrorCodes;
import com.dsapi.dto.OpenAiChatRequest;
import com.dsapi.entity.BizApiKey;
import com.dsapi.exception.BusinessException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * OpenAI 兼容对外聊天服务（计费 + 流式）。
 */
@Service
public class OpenAiService {

    private final ApiKeyService apiKeyService;
    private final BillingService billingService;
    private final ChatService chatService;
    private final DeepSeekLoginService deepSeekLoginService;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public OpenAiService(ApiKeyService apiKeyService,
                         BillingService billingService,
                         ChatService chatService,
                         DeepSeekLoginService deepSeekLoginService) {
        this.apiKeyService = apiKeyService;
        this.billingService = billingService;
        this.chatService = chatService;
        this.deepSeekLoginService = deepSeekLoginService;
    }

    public Object chatCompletions(String authorization, OpenAiChatRequest request) {
        String apiKey = extractApiKey(authorization);
        BizApiKey key = apiKeyService.requireValidKey(apiKey);
        deepSeekLoginService.ensureReady();

        String content = extractLastUserMessage(request);
        ChatLimits.requireWithinLimit(content, "content");
        boolean stream = Boolean.TRUE.equals(request.getStream());

        String requestId = billingService.chargeOnce(key.getUserId(), key.getId());
        String reply = chatService.sendAndCollect(key.getUserId(), content, false, false);

        if (stream) {
            SseEmitter emitter = new SseEmitter(300_000L);
            executor.execute(() -> {
                try {
                    String id = "chatcmpl-" + requestId;
                    // 按块推送以兼容 OpenAI stream
                    int chunk = Math.max(1, reply.length() / 20);
                    for (int i = 0; i < reply.length(); i += chunk) {
                        String part = reply.substring(i, Math.min(reply.length(), i + chunk));
                        Map<String, Object> data = streamChunk(id, part, false);
                        emitter.send(SseEmitter.event().data(data));
                    }
                    emitter.send(SseEmitter.event().data(streamChunk(id, "", true)));
                    emitter.send(SseEmitter.event().data("[DONE]"));
                    emitter.complete();
                } catch (Exception e) {
                    emitter.completeWithError(e);
                }
            });
            return emitter;
        }

        Map<String, Object> body = new HashMap<>();
        body.put("id", "chatcmpl-" + requestId);
        body.put("object", "chat.completion");
        body.put("created", Instant.now().getEpochSecond());
        body.put("model", request.getModel() == null ? "deepseek-chat" : request.getModel());
        Map<String, Object> message = new HashMap<>();
        message.put("role", "assistant");
        message.put("content", reply);
        Map<String, Object> choice = new HashMap<>();
        choice.put("index", 0);
        choice.put("message", message);
        choice.put("finish_reason", "stop");
        body.put("choices", List.of(choice));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }

    private Map<String, Object> streamChunk(String id, String content, boolean done) {
        Map<String, Object> delta = new HashMap<>();
        if (!done) {
            delta.put("content", content);
        }
        Map<String, Object> choice = new HashMap<>();
        choice.put("index", 0);
        choice.put("delta", delta);
        if (done) {
            choice.put("finish_reason", "stop");
        } else {
            choice.put("finish_reason", null);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("object", "chat.completion.chunk");
        data.put("created", Instant.now().getEpochSecond());
        data.put("model", "deepseek-chat");
        data.put("choices", List.of(choice));
        return data;
    }

    private String extractApiKey(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "缺少 Authorization");
        }
        String v = authorization.trim();
        if (v.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return v.substring(7).trim();
        }
        return v;
    }

    private String extractLastUserMessage(OpenAiChatRequest request) {
        if (request == null || request.getMessages() == null || request.getMessages().isEmpty()) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "messages 不能为空");
        }
        for (int i = request.getMessages().size() - 1; i >= 0; i--) {
            Map<String, String> msg = request.getMessages().get(i);
            if (msg != null && "user".equalsIgnoreCase(String.valueOf(msg.get("role")))) {
                String content = msg.get("content");
                if (content != null && !content.isBlank()) {
                    return content;
                }
            }
        }
        throw new BusinessException(ErrorCodes.PARAM_INVALID, "未找到 user 消息");
    }
}
