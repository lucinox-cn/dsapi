package com.dsapi.service;

import com.dsapi.constant.ConfigKeys;
import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.dto.ConfigView;
import com.dsapi.dto.UpdateConfigRequest;
import com.dsapi.entity.SysConfig;
import com.dsapi.enums.RoleType;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.SysConfigRepository;
import com.dsapi.security.AuthContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

/**
 * 全局配置服务：单价与赠送余额。
 */
@Service
public class ConfigService {

    private final SysConfigRepository sysConfigRepository;
    private final OperationLogService operationLogService;

    public ConfigService(SysConfigRepository sysConfigRepository, OperationLogService operationLogService) {
        this.sysConfigRepository = sysConfigRepository;
        this.operationLogService = operationLogService;
    }

    public ConfigView getConfig() {
        return new ConfigView(getUnitPrice(), getGiftBalance());
    }

    public BigDecimal getUnitPrice() {
        return readDecimal(ConfigKeys.UNIT_PRICE, "1.00");
    }

    public BigDecimal getGiftBalance() {
        return readDecimal(ConfigKeys.GIFT_BALANCE, "0.00");
    }

    @Transactional
    public ConfigView updateConfig(UpdateConfigRequest request) {
        requireSuperAdmin();
        BigDecimal unit = scale2(request.getUnitPrice());
        BigDecimal gift = scale2(request.getGiftBalance());
        if (unit.compareTo(BigDecimal.ZERO) < 0 || gift.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCodes.PARAM_INVALID, "金额必须大于等于0");
        }

        Map<String, String> before = new HashMap<>();
        before.put(ConfigKeys.UNIT_PRICE, getUnitPrice().toPlainString());
        before.put(ConfigKeys.GIFT_BALANCE, getGiftBalance().toPlainString());

        upsert(ConfigKeys.UNIT_PRICE, unit.toPlainString(), "单次 API 调用单价");
        upsert(ConfigKeys.GIFT_BALANCE, gift.toPlainString(), "新用户赠送余额");

        Map<String, String> after = new HashMap<>();
        after.put(ConfigKeys.UNIT_PRICE, unit.toPlainString());
        after.put(ConfigKeys.GIFT_BALANCE, gift.toPlainString());
        operationLogService.record(LogActions.BIZ_CONFIG, 0L, LogActions.UPDATE, before, after, AuthContext.getUserId());
        return new ConfigView(unit, gift);
    }

    private void upsert(String key, String value, String remark) {
        SysConfig config = sysConfigRepository
                .findByConfigKeyAndDeleteFlag(key, LogActions.DELETE_FLAG_NORMAL)
                .orElseGet(SysConfig::new);
        config.setConfigKey(key);
        config.setConfigValue(value);
        config.setRemark(remark);
        config.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        config.setUpdateUser(AuthContext.getUserId());
        if (config.getId() == null) {
            config.setCreateUser(AuthContext.getUserId());
        }
        sysConfigRepository.save(config);
    }

    private BigDecimal readDecimal(String key, String defaultValue) {
        return sysConfigRepository.findByConfigKeyAndDeleteFlag(key, LogActions.DELETE_FLAG_NORMAL)
                .map(SysConfig::getConfigValue)
                .map(v -> new BigDecimal(v).setScale(2, RoundingMode.HALF_UP))
                .orElseGet(() -> new BigDecimal(defaultValue).setScale(2, RoundingMode.HALF_UP));
    }

    private BigDecimal scale2(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private void requireSuperAdmin() {
        Integer role = AuthContext.getRoleType();
        if (role == null || role != RoleType.SUPER_ADMIN.getCode()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅超级管理员可修改配置");
        }
    }
}
