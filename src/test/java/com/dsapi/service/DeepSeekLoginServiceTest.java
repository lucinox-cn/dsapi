package com.dsapi.service;

import com.dsapi.deepseek.DeepSeekGateway;
import com.dsapi.deepseek.DeepSeekLoginStages;
import com.dsapi.deepseek.PlaywrightDeepSeekGateway;
import com.dsapi.dto.DeepSeekScheme1Request;
import com.dsapi.dto.DeepSeekStorageImportRequest;
import com.dsapi.dto.DeepSeekWaitRequest;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * DeepSeekLoginService 单元测试。
 * <p>手动构造 Service，避免 Mockito 把 PlaywrightDeepSeekGateway 误注入 DeepSeekGateway。
 */
@ExtendWith(MockitoExtension.class)
class DeepSeekLoginServiceTest {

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

    private DeepSeekLoginService deepSeekLoginService;

    @BeforeEach
    void setUp() {
        deepSeekLoginService = new DeepSeekLoginService(
                deepSeekGateway,
                playwrightDeepSeekGateway,
                sessionRepository,
                logDeepseekLoginRepository,
                operationLogService
        );
        SysUser admin = new SysUser();
        admin.setId(1L);
        admin.setRoleType(RoleType.SUPER_ADMIN.getCode());
        AuthContext.setUser(admin);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // 场景：方案1成功 | 预期：落库日志 success=1，返回 ACTIVE
    @Test
    void should_login_scheme1_success_and_record_log() {
        when(deepSeekGateway.loginScheme1(eq("a@b.com"), eq("x"), eq(true)))
                .thenReturn(new DeepSeekGateway.LoginResult(
                        "SUCCESS", "ok", null, null, "[{\"name\":\"a\",\"value\":\"b\"}]",
                        DeepSeekLoginStages.DONE, "https://chat.deepseek.com/", null));
        when(sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(anyInt(), anyInt()))
                .thenReturn(java.util.Optional.empty());
        when(sessionRepository.save(any())).thenAnswer(inv -> {
            var s = inv.getArgument(0, com.dsapi.entity.BizDeepseekSession.class);
            s.setId(9L);
            return s;
        });
        when(logDeepseekLoginRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(playwrightDeepSeekGateway.isChatReady()).thenReturn(true);
        when(playwrightDeepSeekGateway.switchToHeadlessChatAfterLogin())
                .thenReturn(DeepSeekLoginStages.BROWSER_HEADLESS_CHAT);
        when(playwrightDeepSeekGateway.currentStorageStatePath()).thenReturn("data/deepseek-storage.json");

        DeepSeekScheme1Request req = new DeepSeekScheme1Request();
        req.setDsAccount("a@b.com");
        req.setDsPassword("x");
        req.setHeaded(true);
        var resp = deepSeekLoginService.loginScheme1(req);
        assertEquals("SUCCESS", resp.getLoginStatus());
        assertTrue(Boolean.TRUE.equals(resp.getActive()));
        assertEquals(DeepSeekLoginStages.BROWSER_HEADLESS_CHAT, resp.getBrowserMode());
        verify(playwrightDeepSeekGateway).switchToHeadlessChatAfterLogin();
        verify(logDeepseekLoginRepository, org.mockito.Mockito.atLeastOnce()).save(any());
    }

    // 场景：非超管调用 | 预期：FORBIDDEN
    @Test
    void should_forbid_non_super_admin() {
        SysUser user = new SysUser();
        user.setId(2L);
        user.setRoleType(RoleType.USER.getCode());
        AuthContext.setUser(user);
        assertThrows(BusinessException.class, () -> deepSeekLoginService.startScheme2());
    }

    // 场景：方案2 confirm 缺 jobId | 预期：PARAM_INVALID
    @Test
    void should_reject_confirm_without_job_id() {
        DeepSeekWaitRequest req = new DeepSeekWaitRequest();
        BusinessException ex = assertThrows(BusinessException.class, () -> deepSeekLoginService.confirmScheme2(req));
        assertEquals("400", ex.getCode());
    }

    // 场景：方案2 start | 预期：返回 jobId
    @Test
    void should_start_scheme2_job() {
        when(playwrightDeepSeekGateway.startScheme2Job()).thenReturn("job123");
        when(logDeepseekLoginRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var resp = deepSeekLoginService.startScheme2();
        assertEquals("job123", resp.getJobId());
        assertEquals("WAITING_USER", resp.getLoginStatus());
    }

    // 场景：导入 storageState 成功 | 预期：落库并返回 SUCCESS
    @Test
    void should_import_storage_state() {
        when(playwrightDeepSeekGateway.importStorageStateJson(any()))
                .thenReturn("[{\"name\":\"a\",\"value\":\"b\"}]");
        when(playwrightDeepSeekGateway.currentPageUrl()).thenReturn("https://chat.deepseek.com/");
        when(playwrightDeepSeekGateway.currentStorageStatePath()).thenReturn("data/deepseek-storage.json");
        when(playwrightDeepSeekGateway.currentBrowserHeadless()).thenReturn(true);
        when(playwrightDeepSeekGateway.isChatReady()).thenReturn(true);
        when(sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(anyInt(), anyInt()))
                .thenReturn(java.util.Optional.empty());
        when(sessionRepository.save(any())).thenAnswer(inv -> {
            var s = inv.getArgument(0, com.dsapi.entity.BizDeepseekSession.class);
            s.setId(11L);
            return s;
        });
        when(logDeepseekLoginRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DeepSeekStorageImportRequest req = new DeepSeekStorageImportRequest();
        req.setStorageStateJson("{\"cookies\":[],\"origins\":[]}");
        var resp = deepSeekLoginService.importStorageState(req);
        assertEquals("SUCCESS", resp.getLoginStatus());
        assertTrue(Boolean.TRUE.equals(resp.getActive()));
        assertEquals(DeepSeekLoginStages.STORAGE_IMPORT, resp.getStage());
        verify(playwrightDeepSeekGateway).importStorageStateJson(any());
    }

    // 场景：导入缺正文 | 预期：PARAM_INVALID
    @Test
    void should_reject_empty_storage_import() {
        DeepSeekStorageImportRequest req = new DeepSeekStorageImportRequest();
        BusinessException ex = assertThrows(BusinessException.class,
                () -> deepSeekLoginService.importStorageState(req));
        assertEquals("400", ex.getCode());
    }

    // 场景：Gateway 报未登录 | 预期：业务异常上抛且不落库成功态依赖 Gateway 抛错
    @Test
    void should_propagate_storage_import_not_ready() {
        when(playwrightDeepSeekGateway.importStorageStateJson(any()))
                .thenThrow(new BusinessException("503", "已写入 storageState 但仍未登录"));
        DeepSeekStorageImportRequest req = new DeepSeekStorageImportRequest();
        req.setStorageStateJson("{\"cookies\":[],\"origins\":[]}");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> deepSeekLoginService.importStorageState(req));
        assertEquals("503", ex.getCode());
    }

    // 场景：空白字符串 | 预期：PARAM_INVALID
    @Test
    void should_reject_blank_storage_import() {
        DeepSeekStorageImportRequest req = new DeepSeekStorageImportRequest();
        req.setStorageStateJson("   ");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> deepSeekLoginService.importStorageState(req));
        assertEquals("400", ex.getCode());
    }
}
