package com.dsapi.repository;

import com.dsapi.entity.LogDeepseekLogin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * DeepSeek 登录诊断日志。
 */
public interface LogDeepseekLoginRepository extends JpaRepository<LogDeepseekLogin, Long> {

    List<LogDeepseekLogin> findTop20ByOrderByIdDesc();
}
