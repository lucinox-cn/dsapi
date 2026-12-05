package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.deepseek.DeepSeekGateway;
import com.dsapi.deepseek.DeepSeekLoginStages;
import com.dsapi.deepseek.PlaywrightDeepSeekGateway;
import com.dsapi.deepseek.Scheme2LoginJob;
import com.dsapi.dto.CaptchaSubmitRequest;
import com.dsapi.dto.DeepSeekDiagView;
import com.dsapi.dto.DeepSeekLoginResponse;
import com.dsapi.dto.DeepSeekScheme1Request;
import com.dsapi.dto.DeepSeekScheme2SaveRequest;
import com.dsapi.dto.DeepSeekStorageImportRequest;
import com.dsapi.dto.DeepSeekWaitRequest;
import com.dsapi.entity.BizDeepseekSession;
import com.dsapi.entity.LogDeepseekLogin;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.BizDeepseekSessionRepository;
import com.dsapi.repository.LogDeepseekLoginRepository;
import com.dsapi.security.AuthContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * DeepSeek 登录服务：方案1修复 + 方案2自动捕获 + 诊断落库。
 */
@Service
public class DeepSeekLoginService {

    private final DeepSeekGateway deepSeekGateway;
    private final PlaywrightDeepSeekGateway playwrightDeepSeekGateway;
    private final BizDeepseekSessionRepository sessionRepository;
    private final LogDeepseekLoginRepository logDeepseekLoginRepository;
    private final OperationLogService operationLogService;

    public DeepSeekLoginService(DeepSeekGateway deepSeekGateway,
                                PlaywrightDeepSeekGateway playwrightDeepSeekGateway,
                                BizDeepseekSessionRepository sessionRepository,
                                LogDeepseekLoginRepository logDeepseekLoginRepository,
                                OperationLogService operationLogService) {
        this.deepSeekGateway = deepSeekGateway;
        this.playwrightDeepSeekGateway = playwrightDeepSeekGateway;
        this.sessionRepository = sessionRepository;
        this.logDeepseekLoginRepository = logDeepseekLoginRepository;
        this.operationLogService = operationLogService;
    }

    public DeepSeekLoginResponse status() {
        requireSuperAdmin();
        DeepSeekLoginResponse resp = new DeepSeekLoginResponse();
        boolean memoryReady = deepSeekGateway.isReady();
        boolean dbActive = sessionRepository
                .findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL)
                .isPresent();
        if (!memoryReady && dbActive) {
            memoryReady = restoreIfNeeded();
        }
        boolean chatReady = memoryReady && playwrightDeepSeekGateway.isChatReady();
        boolean active = memoryReady || dbActive;
        resp.setActive(active);
        resp.setChatReady(chatReady);
        if (chatReady) {
            resp.setLoginStatus("SUCCESS");
            resp.setMessage("DeepSeek 已登录且可聊天");
        } else if (active) {
            resp.setLoginStatus("ACTIVE_NOT_READY");
            resp.setMessage("已有登录态，但聊天页未就绪（可重试方案2确认，不会因找框失败被清会话）");
            resp.setStage(DeepSeekLoginStages.WAIT_CHAT_READY);
        } else {
            resp.setLoginStatus("NOT_READY");
            resp.setMessage("DeepSeek 未登录");
        }
        sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL)
                .ifPresent(s -> {
                    resp.setLoginScheme(s.getLoginScheme());
                    if (resp.getStage() == null) {
                        resp.setStage(s.getLastStage());
                    }
                    resp.setPageUrl(s.getPageUrl());
                    resp.setBrowserMode(s.getBrowserMode());
                });
        Boolean headless = playwrightDeepSeekGateway.currentBrowserHeadless();
        if (headless != null) {
            resp.setBrowserVisible(!headless);
            resp.setBrowserMode(headless
                    ? DeepSeekLoginStages.BROWSER_HEADLESS_CHAT
                    : DeepSeekLoginStages.BROWSER_HEADED_CHAT);
        } else if (resp.getBrowserMode() != null) {
            resp.setBrowserVisible(resp.getBrowserMode() == DeepSeekLoginStages.BROWSER_HEADED_CHAT
                    || resp.getBrowserMode() == DeepSeekLoginStages.BROWSER_HEADED_LOGIN);
        }
        return resp;
    }

    /**
     * 超管调试：显示或隐藏 Playwright 浏览器窗口。
     */
    @Transactional
    public DeepSeekLoginResponse setBrowserVisible(boolean visible) {
        requireSuperAdmin();
        if (!playwrightDeepSeekGateway.isReady()) {
            throw new BusinessException(ErrorCodes.DEEPSEEK_NOT_READY, "请先完成 DeepSeek 登录");
        }
        int mode = playwrightDeepSeekGateway.setBrowserVisible(visible);
        sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL)
                .ifPresent(s -> {
                    s.setBrowserMode(mode);
                    s.setStorageStatePath(playwrightDeepSeekGateway.currentStorageStatePath());
                    s.setHeadedFlag(visible ? 1 : 0);
                    s.setLastStage(DeepSeekLoginStages.HEADLESS_SWITCH);
                    s.setUpdateUser(AuthContext.getUserId());
                    sessionRepository.save(s);
                });
        recordLog(2, DeepSeekLoginStages.HEADLESS_SWITCH, 1, null, visible ? "show browser" : "hide browser");
        DeepSeekLoginResponse resp = status();
        resp.setMessage(visible ? "已显示浏览器" : "已隐藏浏览器");
        resp.setBrowserVisible(visible);
        resp.setBrowserMode(mode);
        return resp;
    }

    @Transactional
    public DeepSeekLoginResponse loginScheme1(DeepSeekScheme1Request request) {
        requireSuperAdmin();
        boolean headed = request.getHeaded() == null || Boolean.TRUE.equals(request.getHeaded());
        recordLog(1, DeepSeekLoginStages.OPEN_PAGE, 0, null, null);
        DeepSeekGateway.LoginResult result = deepSeekGateway.loginScheme1(
                request.getDsAccount(), request.getDsPassword(), headed);
        return toResponseAndPersist(result, 1, headed);
    }

    @Transactional
    public DeepSeekLoginResponse waitScheme1(DeepSeekWaitRequest request) {
        requireSuperAdmin();
        if (!StringUtils.hasText(request.getSessionToken())) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "sessionToken 不能为空");
        }
        long timeout = request.getTimeoutMs() == null ? 45000L : request.getTimeoutMs();
        DeepSeekGateway.LoginResult result = deepSeekGateway.waitScheme1Login(request.getSessionToken(), timeout);
        return toResponseAndPersist(result, 1, true);
    }

    @Transactional
    public DeepSeekLoginResponse submitCaptcha(CaptchaSubmitRequest request) {
        requireSuperAdmin();
        DeepSeekWaitRequest wait = new DeepSeekWaitRequest();
        wait.setSessionToken(request.getSessionToken());
        wait.setTimeoutMs(5000L);
        return waitScheme1(wait);
    }

    public DeepSeekLoginResponse startScheme2() {
        requireSuperAdmin();
        String jobId = playwrightDeepSeekGateway.startScheme2Job();
        recordLog(2, DeepSeekLoginStages.WAIT_USER, 0, null, "opened headed window");
        DeepSeekLoginResponse resp = new DeepSeekLoginResponse();
        resp.setLoginStatus("WAITING_USER");
        resp.setLoginScheme(2);
        resp.setStage(DeepSeekLoginStages.WAIT_USER);
        resp.setJobId(jobId);
        resp.setActive(false);
        resp.setMessage("已打开登录窗口，请在窗口内完成登录，然后点击「我已登录」");
        resp.setDiagnosticHint("无需复制 Cookie JSON");
        return resp;
    }

    public DeepSeekLoginResponse scheme2Status(String jobId) {
        requireSuperAdmin();
        Scheme2LoginJob job = playwrightDeepSeekGateway.getScheme2Job(jobId);
        DeepSeekLoginResponse resp = new DeepSeekLoginResponse();
        resp.setJobId(jobId);
        resp.setLoginScheme(2);
        resp.setLoginStatus(job.getStatus());
        resp.setMessage(job.getMessage());
        resp.setStage(DeepSeekLoginStages.WAIT_USER);
        resp.setActive(false);
        return resp;
    }

    @Transactional
    public DeepSeekLoginResponse confirmScheme2(DeepSeekWaitRequest request) {
        requireSuperAdmin();
        if (!StringUtils.hasText(request.getJobId())) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "jobId 不能为空");
        }
        DeepSeekGateway.LoginResult result = playwrightDeepSeekGateway.confirmScheme2Job(request.getJobId());
        return toResponseAndPersist(result, 2, true);
    }

    @Transactional
    public DeepSeekLoginResponse saveScheme2(DeepSeekScheme2SaveRequest request) {
        requireSuperAdmin();
        deepSeekGateway.activateSessionPayload(request.getSessionPayload(), 2);
        persistSession(2, request.getSessionPayload(), DeepSeekLoginStages.DONE, null, null, true,
                DeepSeekLoginStages.BROWSER_HEADED_CHAT, null);
        recordLog(2, DeepSeekLoginStages.DONE, 1, null, null);
        DeepSeekLoginResponse resp = new DeepSeekLoginResponse();
        resp.setLoginStatus("SUCCESS");
        resp.setActive(true);
        resp.setLoginScheme(2);
        resp.setStage(DeepSeekLoginStages.DONE);
        resp.setMessage("高级模式：登录态已保存");
        return resp;
    }

    /**
     * 粘贴导入 deepseek-storage.json（Playwright storageState），适合 Windows 登录后拷到 Linux。
     */
    @Transactional
    public DeepSeekLoginResponse importStorageState(DeepSeekStorageImportRequest request) {
        requireSuperAdmin();
        if (request == null || !StringUtils.hasText(request.getStorageStateJson())) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "storageStateJson 不能为空");
        }
        String payload = playwrightDeepSeekGateway.importStorageStateJson(request.getStorageStateJson());
        String pageUrl = playwrightDeepSeekGateway.currentPageUrl();
        String storagePath = playwrightDeepSeekGateway.currentStorageStatePath();
        boolean headless = Boolean.TRUE.equals(playwrightDeepSeekGateway.currentBrowserHeadless());
        int browserMode = headless
                ? DeepSeekLoginStages.BROWSER_HEADLESS_CHAT
                : DeepSeekLoginStages.BROWSER_HEADED_CHAT;
        if (!StringUtils.hasText(payload)) {
            payload = "[]";
        }
        persistSession(2, payload, DeepSeekLoginStages.STORAGE_IMPORT, pageUrl, null,
                !headless, browserMode, storagePath);
        recordLog(2, DeepSeekLoginStages.STORAGE_IMPORT, 1, pageUrl, null);
        DeepSeekLoginResponse resp = new DeepSeekLoginResponse();
        resp.setLoginStatus("SUCCESS");
        resp.setActive(true);
        resp.setChatReady(playwrightDeepSeekGateway.isChatReady());
        resp.setLoginScheme(2);
        resp.setStage(DeepSeekLoginStages.STORAGE_IMPORT);
        resp.setPageUrl(pageUrl);
        resp.setBrowserMode(browserMode);
        resp.setMessage("已导入 storageState 并恢复登录");
        resp.setDiagnosticHint("文件已写入 " + storagePath);
        return resp;
    }

    public List<DeepSeekDiagView> diagnostics() {
        requireSuperAdmin();
        return logDeepseekLoginRepository.findTop20ByOrderByIdDesc().stream().map(log -> {
            DeepSeekDiagView v = new DeepSeekDiagView();
            v.setId(log.getId());
            v.setLoginScheme(log.getLoginScheme());
            v.setStageCode(log.getStageCode());
            v.setSuccessFlag(log.getSuccessFlag());
            v.setPageUrl(log.getPageUrl());
            v.setErrorMsg(log.getErrorMsg());
            v.setCreateTime(log.getCreateTime());
            return v;
        }).collect(Collectors.toList());
    }

    public void ensureReady() {
        if (deepSeekGateway.isReady()) {
            return;
        }
        if (!restoreIfNeeded()) {
            throw new BusinessException(ErrorCodes.DEEPSEEK_NOT_READY, "DeepSeek 未登录，请超级管理员在接口设置中登录");
        }
    }

    /**
     * 确保可聊天：探针失败时最多用 DB payload 自愈一次；非鉴权失效不清会话。
     */
    public void ensureChatReady() {
        ensureReady();
        if (playwrightDeepSeekGateway.isChatReady()) {
            return;
        }
        if (playwrightDeepSeekGateway.waitUntilChatReady(8000)) {
            return;
        }
        // 一次自愈（Cookie 备份恢复；缺 localStorage 时可能仍失败）
        var sessionOpt = sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL);
        if (sessionOpt.isPresent()) {
            var s = sessionOpt.get();
            try {
                deepSeekGateway.activateSessionPayload(s.getSessionPayload(), s.getLoginScheme());
            } catch (BusinessException ex) {
                if (ErrorCodes.DEEPSEEK_NOT_READY.equals(ex.getCode())) {
                    markInvalid("restore auth expired");
                    throw ex;
                }
                // CHAT_NOT_READY：保留会话
            }
        }
        if (playwrightDeepSeekGateway.isChatReady() || playwrightDeepSeekGateway.waitUntilChatReady(12000)) {
            return;
        }
        if (playwrightDeepSeekGateway.isAuthExpired()) {
            markInvalid("auth expired on chat ready check");
            throw new BusinessException(ErrorCodes.DEEPSEEK_NOT_READY, "登录已失效，请到接口设置重新登录");
        }
        throw new BusinessException(ErrorCodes.CHAT_NOT_READY,
                "聊天页未就绪（未找到输入框）。登录态已保留，请回接口设置重新「打开登录窗口」或再点「我已登录」");
    }

    /**
     * 仅鉴权失效时废会话；UI/找框失败不要调用。
     */
    public void markInvalidIfAuthExpired(String reason) {
        if (playwrightDeepSeekGateway.isAuthExpired()) {
            markInvalid(reason == null ? "auth expired" : reason);
        }
    }

    public void markInvalid() {
        markInvalid("session invalid");
    }

    public void markInvalid(String reason) {
        playwrightDeepSeekGateway.markNotReady();
        sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL)
                .ifPresent(s -> {
                    s.setIsActive(0);
                    s.setLastError(reason);
                    s.setLastStage(DeepSeekLoginStages.FAILED);
                    sessionRepository.save(s);
                });
    }

    private boolean restoreIfNeeded() {
        return sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL)
                .map(s -> {
                    try {
                        boolean preferHeadless = s.getBrowserMode() != null
                                && s.getBrowserMode() == DeepSeekLoginStages.BROWSER_HEADLESS_CHAT;
                        boolean restored = false;
                        if (StringUtils.hasText(s.getStorageStatePath())) {
                            restored = playwrightDeepSeekGateway.restoreFromStorageState(
                                    s.getStorageStatePath(), preferHeadless);
                        }
                        if (!restored) {
                            deepSeekGateway.activateSessionPayload(s.getSessionPayload(), s.getLoginScheme());
                        }
                        s.setLastCheckTime(LocalDateTime.now().format(com.dsapi.entity.BaseEntity.TIME_FMT));
                        sessionRepository.save(s);
                        return true;
                    } catch (Exception e) {
                        s.setIsActive(0);
                        s.setLastError(e.getMessage());
                        sessionRepository.save(s);
                        return false;
                    }
                })
                .orElse(false);
    }

    private DeepSeekLoginResponse toResponseAndPersist(DeepSeekGateway.LoginResult result, int scheme, boolean headed) {
        DeepSeekLoginResponse resp = new DeepSeekLoginResponse();
        resp.setLoginStatus(result.getStatus());
        resp.setMessage(result.getMessage());
        resp.setCaptchaImageBase64(result.getCaptchaImageBase64());
        resp.setLoginScheme(scheme);
        resp.setSessionToken(result.getSessionToken());
        resp.setStage(result.getStage());
        resp.setPageUrl(result.getPageUrl());
        resp.setDiagnosticHint(result.getDiagnosticHint());

        boolean success = "SUCCESS".equals(result.getStatus());
        recordLog(scheme,
                result.getStage() == null ? DeepSeekLoginStages.FAILED : result.getStage(),
                success ? 1 : 0,
                result.getPageUrl(),
                success ? null : result.getMessage());

        if (success) {
            String payload = result.getSessionPayload();
            if (!StringUtils.hasText(payload)) {
                payload = playwrightDeepSeekGateway.currentSessionPayload();
            }
            if (StringUtils.hasText(payload)) {
                int browserMode = DeepSeekLoginStages.BROWSER_HEADED_LOGIN;
                String storagePath = null;
                if (Boolean.TRUE.equals(playwrightDeepSeekGateway.isChatReady())
                        || playwrightDeepSeekGateway.isReady()) {
                    recordLog(scheme, DeepSeekLoginStages.HEADLESS_SWITCH, 0, result.getPageUrl(), "switching");
                    browserMode = playwrightDeepSeekGateway.switchToHeadlessChatAfterLogin();
                    storagePath = playwrightDeepSeekGateway.currentStorageStatePath();
                    boolean headlessOk = browserMode == DeepSeekLoginStages.BROWSER_HEADLESS_CHAT;
                    recordLog(scheme, DeepSeekLoginStages.HEADLESS_SWITCH, headlessOk ? 1 : 0, result.getPageUrl(),
                            headlessOk ? "headless ok" : "fallback headed");
                    if (headlessOk) {
                        resp.setMessage((result.getMessage() == null ? "登录成功" : result.getMessage())
                                + " · 已切换后台无头聊天");
                    } else {
                        resp.setMessage((result.getMessage() == null ? "登录成功" : result.getMessage())
                                + " · 无头切换未成功，仍使用有头窗口");
                        resp.setDiagnosticHint("可检查 chat-headless-after-login 或重新登录");
                    }
                }
                persistSession(scheme, payload, DeepSeekLoginStages.DONE, result.getPageUrl(), null,
                        headed, browserMode, storagePath);
                resp.setActive(true);
                resp.setChatReady(playwrightDeepSeekGateway.isChatReady());
                resp.setBrowserMode(browserMode);
                resp.setStage(DeepSeekLoginStages.DONE);
            } else {
                resp.setActive(false);
                resp.setChatReady(false);
            }
        } else {
            resp.setActive(false);
            resp.setChatReady(false);
            // MIGRATE_FAILED 等：不写入 active 会话
            touchLastSessionError(result);
        }
        return resp;
    }

    private void touchLastSessionError(DeepSeekGateway.LoginResult result) {
        sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL)
                .ifPresent(s -> {
                    s.setLastStage(result.getStage());
                    s.setLastError(result.getMessage());
                    s.setPageUrl(result.getPageUrl());
                    sessionRepository.save(s);
                });
    }

    private void persistSession(int scheme, String payload, String stage, String pageUrl, String error,
                                boolean headed, int browserMode, String storageStatePath) {
        sessionRepository.findFirstByIsActiveAndDeleteFlagOrderByIdDesc(1, LogActions.DELETE_FLAG_NORMAL)
                .ifPresent(old -> {
                    old.setIsActive(0);
                    sessionRepository.save(old);
                });
        BizDeepseekSession session = new BizDeepseekSession();
        session.setLoginScheme(scheme);
        session.setSessionPayload(payload);
        session.setIsActive(1);
        session.setLastCheckTime(LocalDateTime.now().format(com.dsapi.entity.BaseEntity.TIME_FMT));
        session.setLastStage(stage == null ? DeepSeekLoginStages.DONE : stage);
        session.setLastError(error);
        session.setPageUrl(pageUrl);
        session.setHeadedFlag(headed ? 1 : 0);
        session.setBrowserMode(browserMode);
        session.setStorageStatePath(storageStatePath);
        session.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        session.setCreateUser(AuthContext.getUserId());
        session.setUpdateUser(AuthContext.getUserId());
        BizDeepseekSession saved = sessionRepository.save(session);

        Map<String, Object> after = new HashMap<>();
        after.put("id", saved.getId());
        after.put("loginScheme", scheme);
        after.put("stage", stage);
        after.put("browserMode", browserMode);
        operationLogService.record(LogActions.BIZ_DEEPSEEK_SESSION, saved.getId(), LogActions.CREATE, null, after, AuthContext.getUserId());
    }

    private void recordLog(int scheme, String stage, int success, String pageUrl, String errorMsg) {
        LogDeepseekLogin log = new LogDeepseekLogin();
        log.setLoginScheme(scheme);
        log.setStageCode(stage);
        log.setSuccessFlag(success);
        log.setPageUrl(pageUrl);
        log.setErrorMsg(errorMsg);
        log.setOperatorId(AuthContext.getUserId());
        logDeepseekLoginRepository.save(log);
    }

    private void requireSuperAdmin() {
        Integer role = AuthContext.getRoleType();
        if (role == null || role != RoleType.SUPER_ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅超级管理员可操作接口设置");
        }
    }
}
