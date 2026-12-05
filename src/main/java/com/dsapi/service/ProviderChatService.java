package com.dsapi.service;

import com.dsapi.constant.ChatLimits;
import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.dto.ProviderChatData;
import com.dsapi.dto.ProviderChatRequest;
import com.dsapi.entity.BizApiKey;
import com.dsapi.entity.BizApiStickyChat;
import com.dsapi.enums.HistoryMode;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.BizApiStickyChatRepository;
import com.dsapi.repository.BizConversationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 对外模型提供商问答：Body 优先 API Key + 余额 + 联网校验 + 历史模式。
 */
@Service
public class ProviderChatService {

    private final ApiKeyService apiKeyService;
    private final BillingService billingService;
    private final ChatService chatService;
    private final DeepSeekLoginService deepSeekLoginService;
    private final BizApiStickyChatRepository stickyChatRepository;
    private final BizConversationRepository conversationRepository;
    private final OperationLogService operationLogService;

    public ProviderChatService(ApiKeyService apiKeyService,
                               BillingService billingService,
                               ChatService chatService,
                               DeepSeekLoginService deepSeekLoginService,
                               BizApiStickyChatRepository stickyChatRepository,
                               BizConversationRepository conversationRepository,
                               OperationLogService operationLogService) {
        this.apiKeyService = apiKeyService;
        this.billingService = billingService;
        this.chatService = chatService;
        this.deepSeekLoginService = deepSeekLoginService;
        this.stickyChatRepository = stickyChatRepository;
        this.conversationRepository = conversationRepository;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public ProviderChatData chat(ProviderChatRequest request, String authorizationHeader) {
        if (request == null) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "请求体不能为空");
        }
        String apiKey = resolveApiKey(request.getApiKey(), authorizationHeader);
        BizApiKey key = apiKeyService.requireValidKey(apiKey);

        String question = request.getQuestion() == null ? "" : request.getQuestion().trim();
        if (!StringUtils.hasText(question)) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "question 不能为空");
        }
        // 先校验长度再扣费，避免超长请求误扣余额
        ChatLimits.requireWithinLimit(question, "question");
        HistoryMode historyMode = HistoryMode.from(request.getHistoryMode());
        boolean webSearch = Boolean.TRUE.equals(request.getWebSearch());

        deepSeekLoginService.ensureChatReady();
        String requestId = billingService.chargeOnce(key.getUserId(), key.getId());

        Long reuseConvId = null;
        if (historyMode == HistoryMode.SAVE) {
            reuseConvId = resolveStickyConversationId(key);
        }

        ChatService.ProviderSendResult sent = chatService.sendForProvider(
                key.getUserId(), question, false, webSearch, reuseConvId);

        if (historyMode == HistoryMode.SAVE && reuseConvId == null) {
            bindSticky(key, sent.getConversationId());
        }

        ProviderChatData data = new ProviderChatData();
        data.setAnswer(sent.getAnswer());
        data.setConversationId(sent.getConversationId());
        data.setWebSearch(webSearch);
        data.setHistoryMode(historyMode.getCode());
        data.setRequestId(requestId);
        return data;
    }

    /**
     * Body apiKey 优先；为空再用 Authorization Bearer。
     */
    String resolveApiKey(String bodyKey, String authorizationHeader) {
        if (StringUtils.hasText(bodyKey)) {
            return bodyKey.trim();
        }
        if (authorizationHeader != null && !authorizationHeader.isBlank()) {
            String v = authorizationHeader.trim();
            if (v.regionMatches(true, 0, "Bearer ", 0, 7)) {
                String k = v.substring(7).trim();
                if (StringUtils.hasText(k)) {
                    return k;
                }
            }
        }
        throw new BusinessException(ErrorCodes.UNAUTHORIZED, "缺少 API Key（请在 Body.apiKey 传入）");
    }

    private Long resolveStickyConversationId(BizApiKey key) {
        return stickyChatRepository
                .findByApiKeyIdAndDeleteFlag(key.getId(), LogActions.DELETE_FLAG_NORMAL)
                .map(sticky -> {
                    // 会话若已删则作废粘性，下次新建
                    boolean ok = conversationRepository
                            .findByIdAndUserIdAndDeleteFlag(
                                    sticky.getConversationId(), key.getUserId(), LogActions.DELETE_FLAG_NORMAL)
                            .isPresent();
                    if (ok) {
                        return sticky.getConversationId();
                    }
                    sticky.setDeleteFlag(LogActions.DELETE_FLAG_DELETED);
                    sticky.setUpdateUser(key.getUserId());
                    stickyChatRepository.save(sticky);
                    return null;
                })
                .orElse(null);
    }

    private void bindSticky(BizApiKey key, Long conversationId) {
        BizApiStickyChat sticky = new BizApiStickyChat();
        sticky.setApiKeyId(key.getId());
        sticky.setUserId(key.getUserId());
        sticky.setConversationId(conversationId);
        sticky.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        sticky.setCreateUser(key.getUserId());
        sticky.setUpdateUser(key.getUserId());
        stickyChatRepository.save(sticky);
        operationLogService.record(LogActions.BIZ_API_STICKY_CHAT, sticky.getId(), LogActions.CREATE, null, Map.of(
                "apiKeyId", key.getId(),
                "conversationId", conversationId
        ), key.getUserId());
    }
}
