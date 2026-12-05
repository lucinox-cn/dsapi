package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.dto.LoginRequest;
import com.dsapi.dto.LoginResponse;
import com.dsapi.dto.UserView;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.SysUserRepository;
import com.dsapi.security.AuthContext;
import com.dsapi.security.TokenStore;
import com.dsapi.util.PasswordHasher;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 登录鉴权服务。
 */
@Service
public class AuthService {

    private final SysUserRepository sysUserRepository;
    private final PasswordHasher passwordHasher;
    private final TokenStore tokenStore;

    public AuthService(SysUserRepository sysUserRepository, PasswordHasher passwordHasher, TokenStore tokenStore) {
        this.sysUserRepository = sysUserRepository;
        this.passwordHasher = passwordHasher;
        this.tokenStore = tokenStore;
    }

    public LoginResponse login(LoginRequest request) {
        if (!StringUtils.hasText(request.getUsername()) || !StringUtils.hasText(request.getPassword())) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "用户名和密码不能为空");
        }
        SysUser user = sysUserRepository
                .findByUsernameAndDeleteFlag(request.getUsername().trim(), LogActions.DELETE_FLAG_NORMAL)
                .orElseThrow(() -> new BusinessException(ErrorCodes.UNAUTHORIZED, "用户名或密码错误"));
        if (!passwordHasher.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "用户名或密码错误");
        }
        String token = tokenStore.createToken(user.getId());
        return new LoginResponse(
                token,
                user.getId(),
                user.getUsername(),
                RoleType.fromCode(user.getRoleType()).getName(),
                user.getBalance()
        );
    }

    public void logout(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            tokenStore.remove(authorization.substring(7).trim());
        }
    }

    public UserView me() {
        SysUser user = AuthContext.getUser();
        if (user == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "未登录");
        }
        return toView(user);
    }

    public static UserView toView(SysUser user) {
        UserView view = new UserView();
        view.setId(user.getId());
        view.setUsername(user.getUsername());
        view.setPhone(user.getPhone());
        view.setRole(RoleType.fromCode(user.getRoleType()).getName());
        view.setBalance(user.getBalance());
        view.setCreateTime(user.getCreateTime());
        return view;
    }
}
