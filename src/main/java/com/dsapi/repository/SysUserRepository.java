package com.dsapi.repository;

import com.dsapi.entity.SysUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 系统用户数据访问。
 */
public interface SysUserRepository extends JpaRepository<SysUser, Long> {

    Optional<SysUser> findByUsernameAndDeleteFlag(String username, Integer deleteFlag);

    Optional<SysUser> findByIdAndDeleteFlag(Long id, Integer deleteFlag);

    List<SysUser> findByDeleteFlagOrderByIdAsc(Integer deleteFlag);

    boolean existsByUsernameAndDeleteFlag(String username, Integer deleteFlag);

    boolean existsByPhoneAndDeleteFlag(String phone, Integer deleteFlag);
}
