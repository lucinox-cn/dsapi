package com.dsapi.service;

import com.dsapi.constant.ChatLimits;
import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.config.DeepSeekProperties;
import com.dsapi.deepseek.DeepSeekGateway;
import com.dsapi.deepseek.SendResult;
import com.dsapi.dto.ChatSendRequest;
import com.dsapi.dto.ClearHistoryResult;
import com.dsapi.dto.ConversationView;
import com.dsapi.dto.CreateConversationRequest;
import com.dsapi.dto.MessageView;
import com.dsapi.dto.SwitchRequest;
import com.dsapi.dto.SwitchState;
import com.dsapi.entity.BizChatMessage;
import com.dsapi.entity.BizConversation;
import com.dsapi.entity.BizDeepseekTab;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.BizChatMessageRepository;
import com.dsapi.repository.BizConversationRepository;
import com.dsapi.repository.BizDeepseekTabRepository;
import com.dsapi.security.AuthContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Web 聊天服务：落库历史，按用户隔离 DeepSeek 标签，不计费。
 */
@Service
public class ChatService {

    private final BizConversationRepository conversationRepository;
    private final BizChatMessageRepository messageRepository;
    private final BizDeepseekTabRepository tabRepository;
    private final DeepSeekGateway deepSeekGateway;
    private final DeepSeekLoginService deepSeekLoginService;
    private final OperationLogService operationLogService;
    private final ObjectMapper objectMapper;
    private final DeepSeekProperties deepSeekProperties;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public ChatService(BizConversationRepository conversationRepository,
                       BizChatMessageRepository messageRepository,
                       BizDeepseekTabRepository tabRepository,
                       DeepSeekGateway deepSeekGateway,
                       DeepSeekLoginService deepSeekLoginService,
                       OperationLogService operationLogService,
                       ObjectMapper objectMapper,
                       DeepSeekProperties deepSeekProperties) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.tabRepository = tabRepository;
        this.deepSeekGateway = deepSeekGateway;
        this.deepSeekLoginService = deepSeekLoginService;
        this.operationLogService = operationLogService;
        this.objectMapper = objectMapper;
        this.deepSeekProperties = deepSeekProperties;
    }

    @Transactional
    public List<ConversationView> listMine() {
        Long userId = AuthContext.getUserId();
        return conversationRepository
                .findByUserIdAndDeleteFlagOrderByUpdateTimeDescIdDesc(userId, LogActions.DELETE_FLAG_NORMAL)
                .stream()
                .map(this::toView)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConversationView createConversation(CreateConversationRequest request) {
        deepSeekLoginService.ensureChatReady();
        Long userId = AuthContext.getUserId();
        String chatId = deepSeekGateway.openNewChat();

        BizConversation conv = new BizConversation();
        conv.setUserId(userId);
        conv.setTitle(StringUtils.hasText(request.getTitle()) ? request.getTitle() : "新对话");
        conv.setDeepThinking(0);
        conv.setSmartSearch(0);
        conv.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        conv.setCreateUser(userId);
        conv.setUpdateUser(userId);
        BizConversation saved = conversationRepository.save(conv);

        BizDeepseekTab tab = new BizDeepseekTab();
        tab.setConversationId(saved.getId());
        tab.setUserId(userId);
        tab.setDeepseekChatId(chatId);
        tab.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        tab.setCreateUser(userId);
        tab.setUpdateUser(userId);
        tabRepository.save(tab);

        operationLogService.record(LogActions.BIZ_CONVERSATION, saved.getId(), LogActions.CREATE, null, Map.of(
                "id", saved.getId(),
                "title", saved.getTitle(),
                "deepseekChatId", chatId
        ), userId);

        return toView(saved);
    }

    /**
     * 读取 DeepSeek 网页开关态；若指定会话且可读，则回写库（不点击网页）。
     */
    @Transactional
    public SwitchState probeSwitches(Long conversationId) {
        if (!deepSeekGateway.isReady()) {
            return SwitchState.unreadable();
        }
        SwitchState state = deepSeekGateway.readSwitches();
        if (!Boolean.TRUE.equals(state.getReadable())) {
            return state;
        }
        if (conversationId != null) {
            BizConversation conv = requireMine(conversationId);
            Map<String, Object> before = Map.of(
                    "deepThinking", conv.getDeepThinking(),
                    "smartSearch", conv.getSmartSearch()
            );
            if (state.getDeepThinking() != null) {
                conv.setDeepThinking(Boolean.TRUE.equals(state.getDeepThinking()) ? 1 : 0);
            }
            if (state.getSmartSearch() != null) {
                conv.setSmartSearch(Boolean.TRUE.equals(state.getSmartSearch()) ? 1 : 0);
            }
            conv.setUpdateUser(AuthContext.getUserId());
            conversationRepository.save(conv);
            operationLogService.record(LogActions.BIZ_CONVERSATION, conv.getId(), LogActions.UPDATE, before, Map.of(
                    "deepThinking", conv.getDeepThinking(),
                    "smartSearch", conv.getSmartSearch(),
                    "probe", true
            ), AuthContext.getUserId());
        }
        return state;
    }

    /**
     * 超管一键清空：逻辑删除所有人的会话、消息与 DeepSeek 标签映射。
     */
    @Transactional
    public ClearHistoryResult clearAllConversations(boolean confirm) {
        requireSuperAdmin();
        if (!confirm) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "请确认清空");
        }
        Long operatorId = AuthContext.getUserId();

        List<BizConversation> convs = conversationRepository.findByDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        for (BizConversation c : convs) {
            c.setDeleteFlag(LogActions.DELETE_FLAG_DELETED);
            c.setUpdateUser(operatorId);
        }
        if (!convs.isEmpty()) {
            conversationRepository.saveAll(convs);
        }

        List<BizChatMessage> msgs = messageRepository.findByDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        for (BizChatMessage m : msgs) {
            m.setDeleteFlag(LogActions.DELETE_FLAG_DELETED);
            m.setUpdateUser(operatorId);
        }
        if (!msgs.isEmpty()) {
            messageRepository.saveAll(msgs);
        }

        List<BizDeepseekTab> tabs = tabRepository.findByDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        for (BizDeepseekTab t : tabs) {
            t.setDeleteFlag(LogActions.DELETE_FLAG_DELETED);
            t.setUpdateUser(operatorId);
        }
        if (!tabs.isEmpty()) {
            tabRepository.saveAll(tabs);
        }

        ClearHistoryResult result = new ClearHistoryResult(convs.size(), msgs.size(), tabs.size());
        operationLogService.record(LogActions.BIZ_CONVERSATION, 0L, LogActions.DELETE, null, Map.of(
                "action", "CLEAR_ALL",
                "conversationCount", result.getConversationCount(),
                "messageCount", result.getMessageCount(),
                "tabCount", result.getTabCount()
        ), operatorId);
        return result;
    }

    private void requireSuperAdmin() {
        Integer role = AuthContext.getRoleType();
        if (role == null || role != RoleType.SUPER_ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅超级管理员可操作");
        }
    }

    public List<MessageView> listMessages(Long conversationId) {
        BizConversation conv = requireMine(conversationId);
        return messageRepository.findByConversationIdAndDeleteFlagOrderByIdAsc(conv.getId(), LogActions.DELETE_FLAG_NORMAL)
                .stream()
                .map(this::toMessageView)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConversationView updateSwitches(Long conversationId, SwitchRequest request) {
        deepSeekLoginService.ensureChatReady();
        BizConversation conv = requireMine(conversationId);
        Map<String, Object> before = Map.of(
                "deepThinking", conv.getDeepThinking(),
                "smartSearch", conv.getSmartSearch()
        );
        Integer prevThink = conv.getDeepThinking();
        Integer prevSearch = conv.getSmartSearch();
        if (request.getDeepThinking() != null) {
            conv.setDeepThinking(Boolean.TRUE.equals(request.getDeepThinking()) ? 1 : 0);
        }
        if (request.getSmartSearch() != null) {
            conv.setSmartSearch(Boolean.TRUE.equals(request.getSmartSearch()) ? 1 : 0);
        }
        conv.setUpdateUser(AuthContext.getUserId());
        BizConversation saved = conversationRepository.save(conv);

        String chatId = tabRepository.findByConversationIdAndDeleteFlag(conversationId, LogActions.DELETE_FLAG_NORMAL)
                .map(BizDeepseekTab::getDeepseekChatId)
                .orElse(null);
        try {
            deepSeekGateway.syncSwitches(chatId, saved.getDeepThinking() == 1, saved.getSmartSearch() == 1);
        } catch (Exception e) {
            saved.setDeepThinking(prevThink);
            saved.setSmartSearch(prevSearch);
            conversationRepository.save(saved);
            throw new BusinessException(ErrorCodes.SYSTEM_ERROR, "切换失败");
        }
        operationLogService.record(LogActions.BIZ_CONVERSATION, saved.getId(), LogActions.UPDATE, before, Map.of(
                "deepThinking", saved.getDeepThinking(),
                "smartSearch", saved.getSmartSearch()
        ), AuthContext.getUserId());
        return toView(saved);
    }

    public SseEmitter sendStream(ChatSendRequest request) {
        deepSeekLoginService.ensureChatReady();
        if (!StringUtils.hasText(request.getContent())) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "content 不能为空");
        }
        BizConversation conv = requireMine(request.getConversationId());
        Long userId = AuthContext.getUserId();

        if (request.getDeepThinking() != null || request.getSmartSearch() != null) {
            SwitchRequest sw = new SwitchRequest();
            sw.setDeepThinking(request.getDeepThinking());
            sw.setSmartSearch(request.getSmartSearch());
            updateSwitches(conv.getId(), sw);
            conv = requireMine(request.getConversationId());
        }

        BizChatMessage userMsg = new BizChatMessage();
        userMsg.setConversationId(conv.getId());
        userMsg.setRoleName("user");
        userMsg.setContent(request.getContent());
        userMsg.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        userMsg.setCreateUser(userId);
        userMsg.setUpdateUser(userId);
        messageRepository.save(userMsg);

        BizDeepseekTab tab = tabRepository.findByConversationIdAndDeleteFlag(conv.getId(), LogActions.DELETE_FLAG_NORMAL)
                .orElseThrow(() -> new BusinessException(ErrorCodes.SYSTEM_ERROR, "缺少 DeepSeek 标签映射"));

        SseEmitter emitter = new SseEmitter(300_000L);
        BizConversation finalConv = conv;
        executor.execute(() -> {
            try {
                java.util.function.Consumer<String> deltaSink = null;
                if (deepSeekProperties.isStreamDeltaEnabled()) {
                    deltaSink = delta -> {
                        try {
                            emitter.send(SseEmitter.event().name("delta").data(sseTextPayload(delta)));
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    };
                }
                SendResult result = deepSeekGateway.sendMessage(
                        tab.getDeepseekChatId(),
                        request.getContent(),
                        finalConv.getDeepThinking() == 1,
                        finalConv.getSmartSearch() == 1,
                        deltaSink
                );
                String chatId = result.getChatId();
                String fullText = result.getFullText();
                if (chatId != null && !chatId.equals(tab.getDeepseekChatId())) {
                    tab.setDeepseekChatId(chatId);
                    tab.setUpdateUser(userId);
                    tabRepository.save(tab);
                }

                BizChatMessage assistant = new BizChatMessage();
                assistant.setConversationId(finalConv.getId());
                assistant.setRoleName("assistant");
                assistant.setContent(fullText);
                assistant.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
                assistant.setCreateUser(userId);
                assistant.setUpdateUser(userId);
                messageRepository.save(assistant);

                if (!StringUtils.hasText(finalConv.getTitle()) || "新对话".equals(finalConv.getTitle())) {
                    String title = request.getContent();
                    if (title.length() > 30) {
                        title = title.substring(0, 30);
                    }
                    finalConv.setTitle(title);
                    conversationRepository.save(finalConv);
                }

                emitter.send(SseEmitter.event().name("final").data(sseTextPayload(fullText)));
                emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                boolean invalidate = shouldInvalidateSession(e);
                if (invalidate) {
                    deepSeekLoginService.markInvalid("chat auth expired");
                } else {
                    deepSeekLoginService.markInvalidIfAuthExpired("chat failure check");
                }
                try {
                    String code = e instanceof BusinessException be ? be.getCode() : ErrorCodes.SYSTEM_ERROR;
                    String msg = e.getMessage() == null ? "聊天失败" : e.getMessage();
                    String payload = "{\"code\":\"" + code + "\",\"message\":"
                            + toJsonString(msg) + ",\"invalidateSession\":" + invalidate + "}";
                    emitter.send(SseEmitter.event().name("error").data(payload));
                    emitter.complete();
                } catch (IOException ignored) {
                    emitter.completeWithError(e);
                }
            }
        });
        return emitter;
    }

    private String sseTextPayload(String text) {
        try {
            return objectMapper.writeValueAsString(Map.of("t", text == null ? "" : text));
        } catch (Exception e) {
            return "{\"t\":" + toJsonString(text) + "}";
        }
    }

    private boolean shouldInvalidateSession(Exception e) {
        if (e instanceof BusinessException be) {
            return ErrorCodes.DEEPSEEK_NOT_READY.equals(be.getCode());
        }
        return false;
    }

    private String toJsonString(String raw) {
        if (raw == null) {
            return "\"\"";
        }
        return "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * 供对外 API 调用：独立临时会话发送（仍占用独立标签）。
     */
    @Transactional
    public String sendAndCollect(Long userId, String content, boolean deepThinking, boolean smartSearch) {
        ProviderSendResult r = sendForProvider(userId, content, deepThinking, smartSearch, null);
        return r.getAnswer();
    }

    /**
     * 对外提供商发送：conversationId 为空则新建；非空则复用该会话（须属 userId）。
     */
    @Transactional
    public ProviderSendResult sendForProvider(Long userId, String content,
                                              boolean deepThinking, boolean smartSearch,
                                              Long conversationId) {
        deepSeekLoginService.ensureChatReady();
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "question 不能为空");
        }
        ChatLimits.requireWithinLimit(content, "question");

        BizConversation conv;
        BizDeepseekTab tab;
        if (conversationId == null) {
            String chatId = deepSeekGateway.openNewChat();
            conv = new BizConversation();
            conv.setUserId(userId);
            conv.setTitle(content.length() > 30 ? content.substring(0, 30) : content);
            conv.setDeepThinking(deepThinking ? 1 : 0);
            conv.setSmartSearch(smartSearch ? 1 : 0);
            conv.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
            conv.setCreateUser(userId);
            conv.setUpdateUser(userId);
            conv = conversationRepository.save(conv);

            tab = new BizDeepseekTab();
            tab.setConversationId(conv.getId());
            tab.setUserId(userId);
            tab.setDeepseekChatId(chatId);
            tab.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
            tab.setCreateUser(userId);
            tab.setUpdateUser(userId);
            tab = tabRepository.save(tab);
        } else {
            conv = conversationRepository
                    .findByIdAndUserIdAndDeleteFlag(conversationId, userId, LogActions.DELETE_FLAG_NORMAL)
                    .orElseThrow(() -> new BusinessException(ErrorCodes.NOT_FOUND, "粘性会话不存在或已失效"));
            tab = tabRepository.findByConversationIdAndDeleteFlag(conversationId, LogActions.DELETE_FLAG_NORMAL)
                    .orElseThrow(() -> new BusinessException(ErrorCodes.SYSTEM_ERROR, "缺少 DeepSeek 标签映射"));
            conv.setDeepThinking(deepThinking ? 1 : 0);
            conv.setSmartSearch(smartSearch ? 1 : 0);
            conv.setUpdateUser(userId);
            conversationRepository.save(conv);
        }

        // 先同步联网开关（读网页真态再差分），失败则中止
        try {
            deepSeekGateway.syncSwitches(tab.getDeepseekChatId(), deepThinking, smartSearch);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCodes.SYSTEM_ERROR, "切换失败");
        }

        SendResult result = deepSeekGateway.sendMessage(
                tab.getDeepseekChatId(), content, deepThinking, smartSearch, null);
        String full = result.getFullText();
        if (result.getChatId() != null && !result.getChatId().equals(tab.getDeepseekChatId())) {
            tab.setDeepseekChatId(result.getChatId());
            tab.setUpdateUser(userId);
            tabRepository.save(tab);
        }

        saveMsg(conv.getId(), "user", content, userId);
        saveMsg(conv.getId(), "assistant", full, userId);
        return new ProviderSendResult(full, conv.getId());
    }

    /**
     * 提供商发送结果。
     */
    public static final class ProviderSendResult {
        private final String answer;
        private final Long conversationId;

        public ProviderSendResult(String answer, Long conversationId) {
            this.answer = answer;
            this.conversationId = conversationId;
        }

        public String getAnswer() {
            return answer;
        }

        public Long getConversationId() {
            return conversationId;
        }
    }

    private void saveMsg(Long convId, String role, String content, Long userId) {
        BizChatMessage msg = new BizChatMessage();
        msg.setConversationId(convId);
        msg.setRoleName(role);
        msg.setContent(content);
        msg.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        msg.setCreateUser(userId);
        msg.setUpdateUser(userId);
        messageRepository.save(msg);
    }

    private BizConversation requireMine(Long conversationId) {
        return conversationRepository
                .findByIdAndUserIdAndDeleteFlag(conversationId, AuthContext.getUserId(), LogActions.DELETE_FLAG_NORMAL)
                .orElseThrow(() -> new BusinessException(ErrorCodes.NOT_FOUND, "会话不存在"));
    }

    private ConversationView toView(BizConversation c) {
        ConversationView v = new ConversationView();
        v.setId(c.getId());
        v.setTitle(c.getTitle());
        v.setDeepThinking(c.getDeepThinking() != null && c.getDeepThinking() == 1);
        v.setSmartSearch(c.getSmartSearch() != null && c.getSmartSearch() == 1);
        v.setCreateTime(c.getCreateTime());
        return v;
    }

    private MessageView toMessageView(BizChatMessage m) {
        MessageView v = new MessageView();
        v.setId(m.getId());
        v.setRole(m.getRoleName());
        v.setContent(m.getContent());
        v.setCreateTime(m.getCreateTime());
        return v;
    }
}
