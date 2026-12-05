package com.dsapi.repository;

import com.dsapi.entity.LogOperation;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 操作日志数据访问。
 */
public interface LogOperationRepository extends JpaRepository<LogOperation, Long> {
}
