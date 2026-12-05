package com.dsapi.security;

import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存 Token 存储：token -> userId。
 */
@Component
public class TokenStore {

    private final ConcurrentHashMap<String, Long> tokenToUserId = new ConcurrentHashMap<>();

    public String createToken(Long userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenToUserId.put(token, userId);
        return token;
    }

    public Long resolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return tokenToUserId.get(token);
    }

    public void remove(String token) {
        if (token != null) {
            tokenToUserId.remove(token);
        }
    }
}
