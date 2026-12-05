package com.dsapi.config;

import com.dsapi.constant.ConfigKeys;
import com.dsapi.constant.LogActions;
import com.dsapi.entity.SysConfig;
import com.dsapi.entity.SysUser;
import com.dsapi.enums.RoleType;
import com.dsapi.repository.SysConfigRepository;
import com.dsapi.repository.SysUserRepository;
import com.dsapi.util.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.File;
import java.math.BigDecimal;

/**
 * 启动初始化：数据目录、默认管理员、全局配置项。
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SysUserRepository sysUserRepository;
    private final SysConfigRepository sysConfigRepository;
    private final PasswordHasher passwordHasher;

    @Value("${dsapi.data-dir:data}")
    private String dataDir;

    @Value("${dsapi.default-admin.username}")
    private String adminUsername;

    @Value("${dsapi.default-admin.password}")
    private String adminPassword;

    @Value("${dsapi.default-admin.phone}")
    private String adminPhone;

    public DataInitializer(SysUserRepository sysUserRepository,
                           SysConfigRepository sysConfigRepository,
                           PasswordHasher passwordHasher) {
        this.sysUserRepository = sysUserRepository;
        this.sysConfigRepository = sysConfigRepository;
        this.passwordHasher = passwordHasher;
    }

    @Override
    public void run(String... args) {
        ensureDataDirectory();
        ensureDefaultAdmin();
        ensureDefaultConfigs();
    }

    private void ensureDataDirectory() {
        if (dataDir == null || dataDir.isBlank()) {
            return;
        }
        File dir = new File(dataDir);
        if (!dir.exists()) {
            boolean created = dir.mkdirs();
            if (created) {
                log.info("Created data directory: {}", dir.getAbsolutePath());
            }
        }
    }

    private void ensureDefaultAdmin() {
        if (sysUserRepository.existsByUsernameAndDeleteFlag(adminUsername, LogActions.DELETE_FLAG_NORMAL)) {
            return;
        }
        SysUser admin = new SysUser();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(passwordHasher.hash(adminPassword));
        admin.setPhone(adminPhone);
        admin.setRoleType(RoleType.SUPER_ADMIN.getCode());
        admin.setBalance(BigDecimal.ZERO);
        admin.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        sysUserRepository.save(admin);
        log.info("Created default admin user: {}", adminUsername);
    }

    private void ensureDefaultConfigs() {
        ensureConfig(ConfigKeys.UNIT_PRICE, "1.00", "单次 API 调用单价");
        ensureConfig(ConfigKeys.GIFT_BALANCE, "0.00", "新用户赠送余额");
        ensureConfig(ConfigKeys.CHAT_HEADLESS_AFTER_LOGIN, "true", "登录成功后聊天使用无头浏览器");
        ensureConfig(ConfigKeys.REPLY_CAPTURE_MODE, "network_then_dom", "回复采集模式");
    }

    private void ensureConfig(String key, String value, String remark) {
        if (sysConfigRepository.findByConfigKeyAndDeleteFlag(key, LogActions.DELETE_FLAG_NORMAL).isPresent()) {
            return;
        }
        SysConfig config = new SysConfig();
        config.setConfigKey(key);
        config.setConfigValue(value);
        config.setRemark(remark);
        config.setDeleteFlag(LogActions.DELETE_FLAG_NORMAL);
        sysConfigRepository.save(config);
        log.info("Initialized config: {}={}", key, value);
    }
}
