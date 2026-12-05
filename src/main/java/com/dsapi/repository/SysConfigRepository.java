package com.dsapi.repository;

import com.dsapi.entity.SysConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 系统配置数据访问。
 */
public interface SysConfigRepository extends JpaRepository<SysConfig, Long> {

    Optional<SysConfig> findByConfigKeyAndDeleteFlag(String configKey, Integer deleteFlag);
}
