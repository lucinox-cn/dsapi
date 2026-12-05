package com.dsapi.service;

import com.dsapi.deepseek.DeepSeekGateway;
import com.dsapi.deepseek.DeepSeekLoginStages;
import com.dsapi.deepseek.PlaywrightDeepSeekGateway;
import com.dsapi.entity.BizDeepseekSession;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.BizDeepseekSessionRepository;
import com.dsapi.repository.LogDeepseekLoginRepository;
import com.dsapi.security.AuthContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 浏览器显隐服务测试。
 */
@ExtendWith(MockitoExtension.class)
class DeepSeekBrowserVisibilityTest {

    @Mock
    private DeepSeekGateway deepSeekGateway;
    @Mock
    private PlaywrightDeepSeekGateway playwrightDeepSeekGateway;
    @Mock
    private BizDeepseekSessionRepository sessionRepository;
    @Mock
    private LogDeepseekLoginRepository logDeepseekLoginRepository;
    @Mock
    private OperationLogService operationLogService;

    private DeepSeekLoginService service;

    @BeforeEach
    void setUp() {
        service = new DeepSeekLoginService(
                deepSeekGateway, playwrightDeepSeekGateway,
                sessionRepository, logDeepseekLoginRepository, operationLogService);
        SysUser admin = new SysUser();
        admin.setId(1L);
        admin.setRoleType(RoleType.SUPER_ADMIN.getCode());
        AuthContext.setUser(admin);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // 场景：显示浏览器 | 预期：browserMode=HEADED_CHAT
    @Test
    void should_show_browser_when_ready() {
        when(playwrightDeepSeekGateway.isReady()).thenReturn(true);
        when(playwrightDeepSeekGateway.setBrowserVisible(true))
                .thenReturn(DeepSeekLoginStages.BROWSER_HEADED_CHAT);
        when(playwrightDeepSeekGateway.currentStorageStatePath()).thenReturn("data/deepseek-storage.json");
        when(playwrightDeepSeekGateway.currentBrowserHeadless()).thenReturn(false);
        when(playwrightDeepSeekGateway.isChatReady()).thenReturn(true);
        when(deepSeekGateway.isReady()).thenReturn(true);
        BizDeepseekSession session = new BizDeepseekSession();
        session.setId(1L);
        session.setIsActive(1);
        session.setLoginScheme(2);
        when(sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(anyInt(), anyInt()))
                .thenReturn(Optional.of(session));
        when(sessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(logDeepseekLoginRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var resp = service.setBrowserVisible(true);
        assertTrue(Boolean.TRUE.equals(resp.getBrowserVisible()));
        assertEquals(DeepSeekLoginStages.BROWSER_HEADED_CHAT, resp.getBrowserMode());
        verify(playwrightDeepSeekGateway).setBrowserVisible(true);
    }

    // 场景：未登录调显隐 | 预期：业务异常
    @Test
    void should_reject_visibility_when_not_ready() {
        when(playwrightDeepSeekGateway.isReady()).thenReturn(false);
        assertThrows(BusinessException.class, () -> service.setBrowserVisible(true));
    }
}
