package com.dsapi.service;

import com.dsapi.dto.LoginRequest;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.SysUserRepository;
import com.dsapi.security.TokenStore;
import com.dsapi.util.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * AuthService 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private PasswordHasher passwordHasher;
    @Mock
    private TokenStore tokenStore;

    @InjectMocks
    private AuthService authService;

    // 场景：登录成功 | 输入：正确账号密码 | 预期：返回 token
    @Test
    void should_login_success() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPasswordHash("H");
        user.setRoleType(RoleType.SUPER_ADMIN.getCode());
        user.setBalance(BigDecimal.ZERO);
        when(sysUserRepository.findByUsernameAndDeleteFlag("admin", 0)).thenReturn(Optional.of(user));
        when(passwordHasher.matches("123456", "H")).thenReturn(true);
        when(tokenStore.createToken(1L)).thenReturn("tok");

        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("123456");
        var resp = authService.login(req);
        assertEquals("tok", resp.getToken());
        assertEquals("SUPER_ADMIN", resp.getRole());
        assertNotNull(resp.getUserId());
    }

    // 场景：密码错误 | 预期：UNAUTHORIZED
    @Test
    void should_fail_when_bad_password() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPasswordHash("H");
        when(sysUserRepository.findByUsernameAndDeleteFlag("admin", 0)).thenReturn(Optional.of(user));
        when(passwordHasher.matches("bad", "H")).thenReturn(false);
        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("bad");
        assertThrows(BusinessException.class, () -> authService.login(req));
    }
}
