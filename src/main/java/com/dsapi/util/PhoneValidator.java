package com.dsapi.util;

import java.util.regex.Pattern;

/**
 * 手机号格式校验（11 位数字）。
 */
public final class PhoneValidator {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{11}$");

    private PhoneValidator() {
    }

    public static boolean isValid(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone).matches();
    }
}
