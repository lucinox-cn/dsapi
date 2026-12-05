package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.dto.ProviderChatData;
import com.dsapi.dto.ProviderChatRequest;
import com.dsapi.dto.ProviderOpenAiChatRequest;
import com.dsapi.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * OpenAI 协议适配：映射到 {@link ProviderChatService}，不改旧接口行为。
 * <p>支持非流式 JSON，以及 Chatbox 等客户端默认的 stream=true（全文生成后伪流式切块推送）。
 */
@Service
public class ProviderOpenAiService {

    private static final Logger log = LoggerFactory.getLogger(ProviderOpenAiService.class);

    public static final String DEFAULT_MODEL = "deepseek-chat";

    private final ProviderChatService providerChatService;
    private final ExecutorService streamExecutor = Executors.newCachedThreadPool();

    public ProviderOpenAiService(ProviderChatService providerChatService) {
        this.providerChatService = providerChatService;
    }

    /**
     * @return 非流式为 chat.completion Map；流式为 {@link SseEmitter}
     */
    public Object chatCompletions(ProviderOpenAiChatRequest request, String authorizationHeader) {
        if (request == null) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "请求体不能为空");
        }

        String question = extractLastUserContent(request.getMessages());
        ProviderChatRequest providerReq = new ProviderChatRequest();
        providerReq.setApiKey(request.getApiKey());
        providerReq.setQuestion(question);
        providerReq.setWebSearch(request.getWebSearch());
        // OpenAI 兼容接口默认 save（多轮粘性）；显式传 none 则每次新对话
        String historyMode = request.getHistoryMode();
        if (!StringUtils.hasText(historyMode)) {
            historyMode = "save";
        }
        providerReq.setHistoryMode(historyMode);

        ProviderChatData data = providerChatService.chat(providerReq, authorizationHeader);
        String model = StringUtils.hasText(request.getModel()) ? request.getModel().trim() : DEFAULT_MODEL;

        if (Boolean.TRUE.equals(request.getStream())) {
            log.info("Provider OpenAI stream=true (pseudo SSE), requestId={}", data.getRequestId());
            return buildPseudoStream(data, model);
        }
        return toCompletionResponse(data, model);
    }

    /**
     * 取最后一条 role=user 的 content，并归一化为纯文本。
     */
    String extractLastUserContent(List<Map<String, Object>> messages) {
        if (messages == null || messages.isEmpty()) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "messages 不能为空");
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            Map<String, Object> msg = messages.get(i);
            if (msg == null) {
                continue;
            }
            Object role = msg.get("role");
            if (role != null && "user".equalsIgnoreCase(String.valueOf(role))) {
                return normalizeMessageContent(msg.get("content"));
            }
        }
        throw new BusinessException(ErrorCodes.PARAM_INVALID, "未找到 user 消息");
    }

    /**
     * content：String 原样 trim；Array 抽取 type=text 的 text 用换行拼接；其它非法。
     */
    String normalizeMessageContent(Object content) {
        if (content == null) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "user content 不能为空");
        }
        if (content instanceof String s) {
            if (!StringUtils.hasText(s)) {
                throw new BusinessException(ErrorCodes.PARAM_INVALID, "user content 不能为空");
            }
            return s.trim();
        }
        if (content instanceof List<?> list) {
            if (list.isEmpty()) {
                throw new BusinessException(ErrorCodes.PARAM_INVALID, "user content 数组不能为空");
            }
            List<String> texts = new ArrayList<>();
            boolean sawNonText = false;
            for (Object part : list) {
                if (part == null) {
                    continue;
                }
                if (part instanceof String ps) {
                    if (StringUtils.hasText(ps)) {
                        texts.add(ps.trim());
                    }
                    continue;
                }
                if (part instanceof Map<?, ?> map) {
                    Object type = map.get("type");
                    String typeStr = type == null ? "" : String.valueOf(type).trim();
                    if ("text".equalsIgnoreCase(typeStr) || typeStr.isEmpty()) {
                        Object text = map.get("text");
                        if (text == null && typeStr.isEmpty()) {
                            text = map.get("content");
                        }
                        if (text != null && StringUtils.hasText(String.valueOf(text))) {
                            texts.add(String.valueOf(text).trim());
                        }
                    } else {
                        sawNonText = true;
                    }
                    continue;
                }
                throw new BusinessException(ErrorCodes.PARAM_INVALID,
                        "user content 数组元素格式无效，仅支持 text 段或字符串");
            }
            if (texts.isEmpty()) {
                if (sawNonText) {
                    throw new BusinessException(ErrorCodes.PARAM_INVALID,
                            "不支持纯图片等多模态 content，请提供 type=text 文本段");
                }
                throw new BusinessException(ErrorCodes.PARAM_INVALID, "user content 中未找到可用文本");
            }
            return String.join("\n", texts);
        }
        throw new BusinessException(ErrorCodes.PARAM_INVALID,
                "user content 仅支持字符串或数组（OpenAI 多段 text）");
    }

    Map<String, Object> toCompletionResponse(ProviderChatData data, String model) {
        String requestId = data.getRequestId() == null ? "unknown" : data.getRequestId();
        Map<String, Object> message = new HashMap<>();
        message.put("role", "assistant");
        message.put("content", data.getAnswer() == null ? "" : data.getAnswer());

        Map<String, Object> choice = new HashMap<>();
        choice.put("index", 0);
        choice.put("message", message);
        choice.put("finish_reason", "stop");

        Map<String, Object> body = new HashMap<>();
        body.put("id", "chatcmpl-" + requestId);
        body.put("object", "chat.completion");
        body.put("created", Instant.now().getEpochSecond());
        body.put("model", model);
        body.put("choices", List.of(choice));
        return body;
    }

    /**
     * 先完整生成再按块 SSE 推送，兼容 Chatbox 等默认开流式的客户端。
     */
    SseEmitter buildPseudoStream(ProviderChatData data, String model) {
        String reply = data.getAnswer() == null ? "" : data.getAnswer();
        String id = "chatcmpl-" + (data.getRequestId() == null ? "unknown" : data.getRequestId());
        SseEmitter emitter = new SseEmitter(300_000L);
        streamExecutor.execute(() -> {
            try {
                // 首包带 role，部分客户端依赖
                emitter.send(SseEmitter.event().data(streamChunk(id, model, "", false, true)));
                if (!reply.isEmpty()) {
                    int chunk = Math.max(1, reply.length() / 20);
                    for (int i = 0; i < reply.length(); i += chunk) {
                        String part = reply.substring(i, Math.min(reply.length(), i + chunk));
                        emitter.send(SseEmitter.event().data(streamChunk(id, model, part, false, false)));
                    }
                }
                emitter.send(SseEmitter.event().data(streamChunk(id, model, "", true, false)));
                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                log.warn("Provider OpenAI pseudo stream failed: {}", e.getMessage());
                emitter.completeWithError(e);
            }
        });
        return emitter;
    }

    Map<String, Object> streamChunk(String id, String model, String content, boolean done, boolean withRole) {
        Map<String, Object> delta = new HashMap<>();
        if (withRole) {
            delta.put("role", "assistant");
        }
        if (!done) {
            delta.put("content", content == null ? "" : content);
        }
        Map<String, Object> choice = new HashMap<>();
        choice.put("index", 0);
        choice.put("delta", delta);
        choice.put("finish_reason", done ? "stop" : null);

        Map<String, Object> body = new HashMap<>();
        body.put("id", id);
        body.put("object", "chat.completion.chunk");
        body.put("created", Instant.now().getEpochSecond());
        body.put("model", model);
        body.put("choices", List.of(choice));
        return body;
    }
}
