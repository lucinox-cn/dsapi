package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.dto.ChangeBalanceRequest;
import com.dsapi.dto.ChangePasswordRequest;
import com.dsapi.dto.CreateUserRequest;
import com.dsapi.dto.UpdateRoleRequest;
import com.dsapi.dto.UserView;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.BalanceMode;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.SysUserRepository;
import com.dsapi.security.AuthContext;
import com.dsapi.util.PasswordHasher;
import com.dsapi.util.PhoneValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户管理服务。
 */
@Service
public class UserService {

    private final SysUserRepository sysUserRepository;
    private final PasswordHasher passwordHasher;
    private final ConfigService configService;
    private final OperationLogService operationLogService;

    public UserService(SysUserRepository sysUserRepository,
                       PasswordHasher passwordHasher,
                       ConfigService configService,
                       OperationLogService operationLogService) {
        this.sysUserRepository = sysUserRepository;
        this.passwordHasher = passwordHasher;
        this.configService = configService;
        this.operationLogService = operationLogService;
    }

    public List<UserView> listUsers() {
        requireAdminOrAbove();
        return sysUserRepository.findByDeleteFlagOrderByIdAsc(LogActions.DELETE_FLAG_NORMAL)
                .stream()
                .map(AuthService::toView)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserView createUser(CreateUserRequest request) {
        requireSuperAdmin();
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        String phone = request.getPhone() == null ? "" : request.getPhone().trim();
        if (username.length() < 4) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "用户名至少4位");
        }
        if (!StringUtils.hasText(request.getPassword())) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "密码不能为空");
        }
        if (!PhoneValidator.isValid(phone)) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "手机号必须为11位数字");
        }
        if (sysUserRepository.existsByUsernameAndDeleteFlag(username, LogActions.DELETE_FLAG_NORMAL)) {
            throw new BusinessException(ErrorCodes.DUPLICATE, "用户名已存在");
        }
        if (sysUserRepository.existsByPhoneAndDeleteFlag(phone, LogActions.DELETE_FLAG_NORMAL)) {
            throw new BusinessException(ErrorCodes.DUPLICATE, "手机号已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordHasher.hash(request.getPassword()));
        user.setPhone(phone);
        user.setRoleType(RoleType.USER.getCode());
        user.setBalance(configService.getGiftBalance());
        user.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        user.setCreateUser(AuthContext.getUserId());
        user.setUpdateUser(AuthContext.getUserId());
        SysUser saved = sysUserRepository.save(user);

        Map<String, Object> after = snapshot(saved);
        operationLogService.record(LogActions.BIZ_USER, saved.getId(), LogActions.CREATE, null, after, AuthContext.getUserId());
        return AuthService.toView(saved);
    }

    @Transactional
    public UserView updateRole(Long userId, UpdateRoleRequest request) {
        requireSuperAdmin();
        SysUser target = requireActiveUser(userId);
        if (target.getRoleType() == RoleType.SUPER_ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "不能修改超级管理员权限");
        }
        RoleType newRole;
        try {
            newRole = RoleType.fromName(request.getRole());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "角色仅支持 ADMIN 或 USER");
        }
        if (newRole == RoleType.SUPER_ADMIN) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "不能将其他账户修改为超级管理员");
        }

        Map<String, Object> before = snapshot(target);
        target.setRoleType(newRole.getCode());
        target.setUpdateUser(AuthContext.getUserId());
        SysUser saved = sysUserRepository.save(target);
        operationLogService.record(LogActions.BIZ_USER, saved.getId(), LogActions.UPDATE, before, snapshot(saved), AuthContext.getUserId());
        return AuthService.toView(saved);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SysUser operator = AuthContext.getUser();
        if (operator == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "未登录");
        }
        if (!StringUtils.hasText(request.getNewPassword())) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "密码不符合要求");
        }
        if (request.getNewPassword().length() < 4) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "密码不符合要求");
        }

        SysUser target = requireActiveUser(userId);
        boolean self = operator.getId().equals(userId);

        if (self) {
            if (!StringUtils.hasText(request.getOldPassword())
                    || !passwordHasher.matches(request.getOldPassword(), target.getPasswordHash())) {
                throw new BusinessException(ErrorCodes.PARAM_INVALID, "原密码不正确");
            }
        } else {
            assertCanManagePasswordOrDelete(operator, target);
        }

        Map<String, Object> before = snapshot(target);
        target.setPasswordHash(passwordHasher.hash(request.getNewPassword()));
        target.setUpdateUser(operator.getId());
        SysUser saved = sysUserRepository.save(target);
        Map<String, Object> after = snapshot(saved);
        after.put("passwordHash", "***");
        before.put("passwordHash", "***");
        operationLogService.record(LogActions.BIZ_USER, saved.getId(), LogActions.UPDATE, before, after, operator.getId());
    }

    @Transactional
    public void softDelete(Long userId) {
        SysUser operator = AuthContext.getUser();
        if (operator == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "未登录");
        }
        SysUser target = requireActiveUser(userId);
        if (target.getRoleType() == RoleType.SUPER_ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "不能删除超级管理员");
        }
        assertCanManagePasswordOrDelete(operator, target);

        Map<String, Object> before = snapshot(target);
        target.setDeleteFlag(LogActions.DELETE_FLAG_DELETED);
        target.setUpdateUser(operator.getId());
        sysUserRepository.save(target);
        operationLogService.record(LogActions.BIZ_USER, target.getId(), LogActions.DELETE, before, null, operator.getId());
    }

    @Transactional
    public UserView changeBalance(Long userId, ChangeBalanceRequest request) {
        SysUser operator = AuthContext.getUser();
        if (operator == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "未登录");
        }
        SysUser target = requireActiveUser(userId);
        assertCanChangeBalance(operator, target);

        BalanceMode mode;
        try {
            mode = BalanceMode.valueOf(request.getMode().trim().toUpperCase());
        } catch (Exception e) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "mode 仅支持 SET/INCR/DECR");
        }
        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "amount 必须大于等于0");
        }

        Map<String, Object> before = snapshot(target);
        BigDecimal current = target.getBalance() == null ? BigDecimal.ZERO : target.getBalance();
        BigDecimal next;
        switch (mode) {
            case SET -> next = amount;
            case INCR -> next = current.add(amount);
            case DECR -> next = current.subtract(amount);
            default -> throw new BusinessException(ErrorCodes.PARAM_INVALID, "未知余额模式");
        }
        next = next.setScale(2, RoundingMode.HALF_UP);
        if (next.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "余额不能小于0");
        }
        target.setBalance(next);
        target.setUpdateUser(operator.getId());
        SysUser saved = sysUserRepository.save(target);
        operationLogService.record(LogActions.BIZ_USER, saved.getId(), LogActions.UPDATE, before, snapshot(saved), operator.getId());
        return AuthService.toView(saved);
    }

    private void assertCanManagePasswordOrDelete(SysUser operator, SysUser target) {
        int opRole = operator.getRoleType();
        int targetRole = target.getRoleType();
        if (targetRole == RoleType.SUPER_ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "无权操作");
        }
        if (opRole == RoleType.SUPER_ADMIN.getCode()) {
            return;
        }
        if (opRole == RoleType.ADMIN.getCode()) {
            if (targetRole != RoleType.USER.getCode()) {
                throw new BusinessException(ErrorCodes.FORBIDDEN, "无权操作");
            }
            return;
        }
        throw new BusinessException(ErrorCodes.FORBIDDEN, "无权操作");
    }

    private void assertCanChangeBalance(SysUser operator, SysUser target) {
        int opRole = operator.getRoleType();
        int targetRole = target.getRoleType();
        if (opRole == RoleType.SUPER_ADMIN.getCode()) {
            return;
        }
        if (opRole == RoleType.ADMIN.getCode()) {
            if (targetRole != RoleType.USER.getCode()) {
                throw new BusinessException(ErrorCodes.FORBIDDEN, "管理员仅能更改普通用户余额");
            }
            return;
        }
        throw new BusinessException(ErrorCodes.FORBIDDEN, "无权限更改余额");
    }

    private SysUser requireActiveUser(Long userId) {
        return sysUserRepository.findByIdAndDeleteFlag(userId, LogActions.DELETE_FLAG_NORMAL)
                .orElseThrow(() -> new BusinessException(ErrorCodes.NOT_FOUND, "用户不存在"));
    }

    private void requireSuperAdmin() {
        Integer role = AuthContext.getRoleType();
        if (role == null || role != RoleType.SUPER_ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅超级管理员可操作");
        }
    }

    private void requireAdminOrAbove() {
        Integer role = AuthContext.getRoleType();
        if (role == null || role > RoleType.ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "无权限");
        }
    }

    private Map<String, Object> snapshot(SysUser user) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("phone", user.getPhone());
        map.put("roleType", user.getRoleType());
        map.put("balance", user.getBalance());
        map.put("deleteFlag", user.getDeleteFlag());
        return map;
    }
}
