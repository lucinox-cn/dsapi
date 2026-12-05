package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.dto.CreateApiKeyRequest;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.BizApiKeyRepository;
import com.dsapi.repository.SysUserRepository;
import com.dsapi.security.AuthContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * API Key 备注必填校验。
 */
@ExtendWith(MockitoExtension.class)
class ApiKeyServiceTest {

    @Mock
    private BizApiKeyRepository bizApiKeyRepository;
    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private OperationLogService operationLogService;

    @InjectMocks
    private ApiKeyService apiKeyService;

    @BeforeEach
    void setUp() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setRoleType(RoleType.USER.getCode());
        AuthContext.setUser(user);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // 场景：备注为空 | 预期：PARAM_INVALID
    @Test
    void should_reject_blank_key_name() {
        CreateApiKeyRequest req = new CreateApiKeyRequest();
        req.setName("   ");
        BusinessException ex = assertThrows(BusinessException.class, () -> apiKeyService.create(req));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
        verify(bizApiKeyRepository, never()).save(any());
    }

    // 场景：备注过长 | 预期：PARAM_INVALID
    @Test
    void should_reject_key_name_longer_than_64() {
        CreateApiKeyRequest req = new CreateApiKeyRequest();
        req.setName("a".repeat(65));
        BusinessException ex = assertThrows(BusinessException.class, () -> apiKeyService.create(req));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
        verify(bizApiKeyRepository, never()).save(any());
    }
}
