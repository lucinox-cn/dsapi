package com.dsapi.util;

/**
 * API Key 脱敏展示。
 */
public final class ApiKeyMasker {

    private ApiKeyMasker() {
    }

    public static String mask(String apiKey) {
        if (apiKey == null || apiKey.length() <= 4) {
            return "****";
        }
        return apiKey.substring(0, 2) + "****" + apiKey.substring(apiKey.length() - 2);
    }
}
