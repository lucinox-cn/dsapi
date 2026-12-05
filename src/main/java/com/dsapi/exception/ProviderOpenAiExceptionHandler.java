package com.dsapi.exception;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.controller.ProviderOpenAiController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 仅作用于 {@link ProviderOpenAiController}：返回 OpenAI 风格 error 对象（强制 JSON）。
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = ProviderOpenAiController.class)
public class ProviderOpenAiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ProviderOpenAiExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusiness(BusinessException ex) {
        return json(HttpStatus.OK, errorBody(ex.getMessage(), mapType(ex.getCode()), ex.getCode()));
    }

    @ExceptionHandler(SystemException.class)
    public ResponseEntity<Map<String, Object>> handleSystem(SystemException ex) {
        log.error("Provider OpenAI system error: {}", ex.getMessage(), ex);
        return json(HttpStatus.INTERNAL_SERVER_ERROR,
                errorBody(ex.getMessage(), "server_error", ex.getCode()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception ex) {
        log.error("Provider OpenAI unhandled", ex);
        return json(HttpStatus.INTERNAL_SERVER_ERROR,
                errorBody("系统内部错误", "server_error", ErrorCodes.SYSTEM_ERROR));
    }

    private static ResponseEntity<Map<String, Object>> json(HttpStatus status, Map<String, Object> body) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    private static Map<String, Object> errorBody(String message, String type, String code) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("message", message == null ? "" : message);
        err.put("type", type);
        err.put("code", code);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("error", err);
        return root;
    }

    private static String mapType(String code) {
        if (ErrorCodes.UNAUTHORIZED.equals(code)) {
            return "authentication_error";
        }
        if (ErrorCodes.PARAM_INVALID.equals(code)) {
            return "invalid_request_error";
        }
        if (ErrorCodes.INSUFFICIENT_BALANCE.equals(code) || "402".equals(code)) {
            return "insufficient_quota";
        }
        return "api_error";
    }
}
