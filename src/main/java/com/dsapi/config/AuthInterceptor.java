package com.dsapi.config;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.dto.ApiResponse;
import com.dsapi.entity.SysUser;
import com.dsapi.repository.SysUserRepository;
import com.dsapi.security.AuthContext;
import com.dsapi.security.TokenStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * /api/** 鉴权拦截器：校验 Bearer Token 并注入当前用户上下文。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final TokenStore tokenStore;
    private final SysUserRepository sysUserRepository;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(TokenStore tokenStore, SysUserRepository sysUserRepository, ObjectMapper objectMapper) {
        this.tokenStore = tokenStore;
        this.sysUserRepository = sysUserRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String path = request.getRequestURI();

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (path.startsWith("/v1/")) {
            return true;
        }
        if (!path.startsWith("/api/")) {
            return true;
        }
        if ("/api/auth/login".equals(path)) {
            return true;
        }

        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            writeUnauthorized(response);
            return false;
        }

        String token = authorization.substring(7).trim();
        Long userId = tokenStore.resolve(token);
        if (userId == null) {
            writeUnauthorized(response);
            return false;
        }

        SysUser user = sysUserRepository
                .findByIdAndDeleteFlag(userId, LogActions.DELETE_FLAG_NORMAL)
                .orElse(null);
        if (user == null) {
            tokenStore.remove(token);
            writeUnauthorized(response);
            return false;
        }

        AuthContext.setUser(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AuthContext.clear();
    }

    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiResponse<Void> body = ApiResponse.fail(ErrorCodes.UNAUTHORIZED, "未登录或 token 无效");
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
