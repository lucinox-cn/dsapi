package com.dsapi.repository;

import com.dsapi.entity.BizDeepseekSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * DeepSeek 登录态数据访问。
 */
public interface BizDeepseekSessionRepository extends JpaRepository<BizDeepseekSession, Long> {

    Optional<BizDeepseekSession> findFirstByIsActiveAndDeleteFlagOrderByIdDesc(Integer isActive, Integer deleteFlag);
}
