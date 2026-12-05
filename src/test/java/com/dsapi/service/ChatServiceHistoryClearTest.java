package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.config.DeepSeekProperties;
import com.dsapi.deepseek.DeepSeekGateway;
import com.dsapi.dto.ClearHistoryResult;
import com.dsapi.dto.SwitchState;
import com.dsapi.entity.BizChatMessage;
import com.dsapi.entity.BizConversation;
import com.dsapi.entity.BizDeepseekTab;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.BizChatMessageRepository;
import com.dsapi.repository.BizConversationRepository;
import com.dsapi.repository.BizDeepseekTabRepository;
import com.dsapi.security.AuthContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 历史全量展示纠偏 + 超管一键清空。
 */
@ExtendWith(MockitoExtension.class)
class ChatServiceHistoryClearTest {

    @Mock
    private BizConversationRepository conversationRepository;
    @Mock
    private BizChatMessageRepository messageRepository;
    @Mock
    private BizDeepseekTabRepository tabRepository;
    @Mock
    private DeepSeekGateway deepSeekGateway;
    @Mock
    private DeepSeekLoginService deepSeekLoginService;
    @Mock
    private OperationLogService operationLogService;
    @Mock
    private DeepSeekProperties deepSeekProperties;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(
                conversationRepository,
                messageRepository,
                tabRepository,
                deepSeekGateway,
                deepSeekLoginService,
                operationLogService,
                new ObjectMapper(),
                deepSeekProperties
        );
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // 场景：超管 confirm=true | 预期：会话/消息/tab 全部逻辑删
    @Test
    void should_clear_all_history_when_super_admin_confirms() {
        setUser(1L, RoleType.SUPER_ADMIN);
        BizConversation c = conv(1L);
        BizChatMessage m = msg(10L, 1L);
        BizDeepseekTab t = tab(20L, 1L);
        when(conversationRepository.findByDeleteFlag(LogActions.DELETE_FLAG_NORMAL)).thenReturn(List.of(c));
        when(messageRepository.findByDeleteFlag(LogActions.DELETE_FLAG_NORMAL)).thenReturn(List.of(m));
        when(tabRepository.findByDeleteFlag(LogActions.DELETE_FLAG_NORMAL)).thenReturn(List.of(t));

        ClearHistoryResult r = chatService.clearAllConversations(true);
        assertEquals(1, r.getConversationCount());
        assertEquals(1, r.getMessageCount());
        assertEquals(1, r.getTabCount());
        assertEquals(LogActions.DELETE_FLAG_DELETED, c.getDeleteFlag());
        assertEquals(LogActions.DELETE_FLAG_DELETED, m.getDeleteFlag());
        assertEquals(LogActions.DELETE_FLAG_DELETED, t.getDeleteFlag());
        verify(conversationRepository).saveAll(anyList());
        verify(messageRepository).saveAll(anyList());
        verify(tabRepository).saveAll(anyList());
    }

    // 场景：confirm=false | 预期：PARAM_INVALID
    @Test
    void should_reject_clear_without_confirm() {
        setUser(1L, RoleType.SUPER_ADMIN);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> chatService.clearAllConversations(false));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
        verify(conversationRepository, never()).saveAll(anyList());
    }

    // 场景：普通用户 | 预期：FORBIDDEN
    @Test
    void should_forbid_clear_for_non_super_admin() {
        setUser(2L, RoleType.USER);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> chatService.clearAllConversations(true));
        assertEquals(ErrorCodes.FORBIDDEN, ex.getCode());
    }

    // 场景：列表不裁剪 | 预期：返回全部 3 条
    @Test
    void should_list_all_conversations_without_prune() {
        setUser(1L, RoleType.USER);
        when(conversationRepository.findByUserIdAndDeleteFlagOrderByUpdateTimeDescIdDesc(
                1L, LogActions.DELETE_FLAG_NORMAL))
                .thenReturn(List.of(conv(3L), conv(2L), conv(1L)));
        assertEquals(3, chatService.listMine().size());
        verify(conversationRepository, never()).saveAll(anyList());
    }

    // 场景：网关未就绪初检 | 预期：readable=false（保留上迭代能力）
    @Test
    void should_return_unreadable_when_gateway_not_ready() {
        setUser(1L, RoleType.USER);
        when(deepSeekGateway.isReady()).thenReturn(false);
        SwitchState out = chatService.probeSwitches(1L);
        assertFalse(Boolean.TRUE.equals(out.getReadable()));
    }

    private void setUser(Long id, RoleType role) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setRoleType(role.getCode());
        AuthContext.setUser(user);
    }

    private static BizConversation conv(Long id) {
        BizConversation c = new BizConversation();
        c.setId(id);
        c.setUserId(1L);
        c.setTitle("t" + id);
        c.setDeepThinking(0);
        c.setSmartSearch(0);
        c.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        c.setUpdateTime("2026-08-04 12:00:0" + id);
        return c;
    }

    private static BizChatMessage msg(Long id, Long convId) {
        BizChatMessage m = new BizChatMessage();
        m.setId(id);
        m.setConversationId(convId);
        m.setRoleName("user");
        m.setContent("x");
        m.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        return m;
    }

    private static BizDeepseekTab tab(Long id, Long convId) {
        BizDeepseekTab t = new BizDeepseekTab();
        t.setId(id);
        t.setConversationId(convId);
        t.setUserId(1L);
        t.setDeepseekChatId("chat-x");
        t.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        return t;
    }
}
