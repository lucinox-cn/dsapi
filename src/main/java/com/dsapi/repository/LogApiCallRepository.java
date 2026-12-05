package com.dsapi.repository;

import com.dsapi.entity.LogApiCall;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * API 调用扣费日志数据访问。
 */
public interface LogApiCallRepository extends JpaRepository<LogApiCall, Long> {
}
