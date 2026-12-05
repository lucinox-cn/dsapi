package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.dto.ChangeBalanceRequest;
import com.dsapi.dto.CreateUserRequest;
import com.dsapi.dto.UpdateRoleRequest;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.SysUserRepository;
import com.dsapi.security.AuthContext;
import com.dsapi.util.PasswordHasher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UserService 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private PasswordHasher passwordHasher;
    @Mock
    private ConfigService configService;
    @Mock
    private OperationLogService operationLogService;

    @InjectMocks
    private UserService userService;

    private SysUser superAdmin;

    @BeforeEach
    void setUp() {
        superAdmin = new SysUser();
        superAdmin.setId(1L);
        superAdmin.setUsername("admin");
        superAdmin.setRoleType(RoleType.SUPER_ADMIN.getCode());
        AuthContext.setUser(superAdmin);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // 场景：超管创建用户 | 输入：合法三要素 | 预期：默认 USER 且赠送余额
    @Test
    void should_create_user_with_gift_balance_when_super_admin() {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("user01");
        req.setPassword("pass");
        req.setPhone("13900000001");
        when(sysUserRepository.existsByUsernameAndDeleteFlag("user01", LogActions.DELETE_FLAG_NORMAL)).thenReturn(false);
        when(sysUserRepository.existsByPhoneAndDeleteFlag("13900000001", LogActions.DELETE_FLAG_NORMAL)).thenReturn(false);
        when(passwordHasher.hash("pass")).thenReturn("HASH");
        when(configService.getGiftBalance()).thenReturn(new BigDecimal("10.00"));
        when(sysUserRepository.save(any(SysUser.class))).thenAnswer(inv -> {
            SysUser u = inv.getArgument(0);
            u.setId(2L);
            return u;
        });

        var view = userService.createUser(req);
        assertEquals("USER", view.getRole());
        assertEquals(new BigDecimal("10.00"), view.getBalance());
        verify(operationLogService).record(eq(LogActions.BIZ_USER), eq(2L), eq(LogActions.CREATE), any(), any(), eq(1L));
    }

    // 场景：用户名过短 | 输入：abc | 预期：PARAM_INVALID
    @Test
    void should_reject_username_shorter_than_4() {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("abc");
        req.setPassword("pass");
        req.setPhone("13900000001");
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.createUser(req));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
    }

    // 场景：禁止升超管 | 输入：role=SUPER_ADMIN | 预期：FORBIDDEN
    @Test
    void should_forbid_promote_to_super_admin() {
        SysUser target = new SysUser();
        target.setId(3L);
        target.setRoleType(RoleType.USER.getCode());
        when(sysUserRepository.findByIdAndDeleteFlag(3L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(target));
        UpdateRoleRequest req = new UpdateRoleRequest();
        req.setRole("SUPER_ADMIN");
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.updateRole(3L, req));
        assertEquals(ErrorCodes.FORBIDDEN, ex.getCode());
    }

    // 场景：管理员改其他管理员余额 | 预期：FORBIDDEN
    @Test
    void should_forbid_admin_change_another_admin_balance() {
        SysUser admin = new SysUser();
        admin.setId(10L);
        admin.setRoleType(RoleType.ADMIN.getCode());
        AuthContext.setUser(admin);

        SysUser otherAdmin = new SysUser();
        otherAdmin.setId(11L);
        otherAdmin.setRoleType(RoleType.ADMIN.getCode());
        otherAdmin.setBalance(new BigDecimal("5.00"));
        when(sysUserRepository.findByIdAndDeleteFlag(11L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(otherAdmin));

        ChangeBalanceRequest req = new ChangeBalanceRequest();
        req.setMode("SET");
        req.setAmount(new BigDecimal("1.00"));
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.changeBalance(11L, req));
        assertEquals(ErrorCodes.FORBIDDEN, ex.getCode());
    }

    // 场景：SET 余额 | 输入：20.1 | 预期：保存 scale 2
    @Test
    void should_set_balance_with_scale_2() {
        SysUser target = new SysUser();
        target.setId(5L);
        target.setUsername("u5");
        target.setPhone("13900000005");
        target.setRoleType(RoleType.USER.getCode());
        target.setBalance(new BigDecimal("1.00"));
        when(sysUserRepository.findByIdAndDeleteFlag(5L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(target));
        when(sysUserRepository.save(any(SysUser.class))).thenAnswer(inv -> inv.getArgument(0));

        ChangeBalanceRequest req = new ChangeBalanceRequest();
        req.setMode("SET");
        req.setAmount(new BigDecimal("20.1"));
        var view = userService.changeBalance(5L, req);
        assertEquals(new BigDecimal("20.10"), view.getBalance());

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(sysUserRepository).save(captor.capture());
        assertEquals(new BigDecimal("20.10"), captor.getValue().getBalance());
    }

    // 场景：自助改密成功 | 输入：旧密正确+新密≥4 | 预期：哈希更新
    @Test
    void should_change_own_password_when_old_matches() {
        superAdmin.setPasswordHash("OLD_HASH");
        when(sysUserRepository.findByIdAndDeleteFlag(1L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(superAdmin));
        when(passwordHasher.matches("oldpwd", "OLD_HASH")).thenReturn(true);
        when(passwordHasher.hash("new1")).thenReturn("NEW_HASH");
        when(sysUserRepository.save(any(SysUser.class))).thenAnswer(inv -> inv.getArgument(0));

        com.dsapi.dto.ChangePasswordRequest req = new com.dsapi.dto.ChangePasswordRequest();
        req.setOldPassword("oldpwd");
        req.setNewPassword("new1");
        userService.changePassword(1L, req);
        assertEquals("NEW_HASH", superAdmin.getPasswordHash());
    }

    // 场景：新密码过短 | 输入：abc | 预期：PARAM_INVALID
    @Test
    void should_reject_password_shorter_than_4() {
        com.dsapi.dto.ChangePasswordRequest req = new com.dsapi.dto.ChangePasswordRequest();
        req.setOldPassword("x");
        req.setNewPassword("abc");
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.changePassword(1L, req));
        assertEquals(ErrorCodes.PARAM_INVALID, ex.getCode());
    }

    // 场景：管理员改普通用户密码 | 预期：成功且无需旧密
    @Test
    void should_admin_reset_user_password_without_old() {
        SysUser admin = new SysUser();
        admin.setId(10L);
        admin.setRoleType(RoleType.ADMIN.getCode());
        AuthContext.setUser(admin);

        SysUser user = new SysUser();
        user.setId(20L);
        user.setRoleType(RoleType.USER.getCode());
        user.setPasswordHash("H1");
        when(sysUserRepository.findByIdAndDeleteFlag(20L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(user));
        when(passwordHasher.hash("abcd")).thenReturn("H2");
        when(sysUserRepository.save(any(SysUser.class))).thenAnswer(inv -> inv.getArgument(0));

        com.dsapi.dto.ChangePasswordRequest req = new com.dsapi.dto.ChangePasswordRequest();
        req.setNewPassword("abcd");
        userService.changePassword(20L, req);
        assertEquals("H2", user.getPasswordHash());
    }

    // 场景：管理员改其他管理员密码 | 预期：FORBIDDEN
    @Test
    void should_forbid_admin_reset_another_admin_password() {
        SysUser admin = new SysUser();
        admin.setId(10L);
        admin.setRoleType(RoleType.ADMIN.getCode());
        AuthContext.setUser(admin);

        SysUser other = new SysUser();
        other.setId(11L);
        other.setRoleType(RoleType.ADMIN.getCode());
        when(sysUserRepository.findByIdAndDeleteFlag(11L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(other));

        com.dsapi.dto.ChangePasswordRequest req = new com.dsapi.dto.ChangePasswordRequest();
        req.setNewPassword("abcd");
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.changePassword(11L, req));
        assertEquals(ErrorCodes.FORBIDDEN, ex.getCode());
    }
}
