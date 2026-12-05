package com.dsapi.service;

import com.dsapi.entity.LogOperation;
import com.dsapi.repository.LogOperationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 操作日志写入服务。
 */
@Service
public class OperationLogService {

    private static final Logger log = LoggerFactory.getLogger(OperationLogService.class);

    private final LogOperationRepository logOperationRepository;
    private final ObjectMapper objectMapper;

    public OperationLogService(LogOperationRepository logOperationRepository, ObjectMapper objectMapper) {
        this.logOperationRepository = logOperationRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(String bizType, Long bizId, String action, Object before, Object after, Long operatorId) {
        LogOperation op = new LogOperation();
        op.setBizType(bizType);
        op.setBizId(bizId);
        op.setActionType(action);
        op.setBeforeData(toJsonSafe(before));
        op.setAfterData(toJsonSafe(after));
        op.setOperatorId(operatorId);
        logOperationRepository.save(op);
    }

    private String toJsonSafe(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("Serialize operation log failed: {}", e.getMessage());
            return String.valueOf(obj);
        }
    }
}
