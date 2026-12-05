package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.entity.LogApiCall;
import com.dsapi.entity.SysUser;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.LogApiCallRepository;
import com.dsapi.repository.SysUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * BillingService 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock
    private SysUserRepository sysUserRepository;
    @Mock
    private LogApiCallRepository logApiCallRepository;
    @Mock
    private ConfigService configService;

    @InjectMocks
    private BillingService billingService;

    // 场景：余额充足扣费 | 输入：余额10 单价1 | 预期：余额9.00
    @Test
    void should_charge_once_when_balance_enough() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setBalance(new BigDecimal("10.00"));
        when(sysUserRepository.findByIdAndDeleteFlag(1L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(user));
        when(configService.getUnitPrice()).thenReturn(new BigDecimal("1.00"));
        when(sysUserRepository.save(any(SysUser.class))).thenAnswer(inv -> inv.getArgument(0));
        when(logApiCallRepository.save(any(LogApiCall.class))).thenAnswer(inv -> inv.getArgument(0));

        billingService.chargeOnce(1L, 9L);
        assertEquals(new BigDecimal("9.00"), user.getBalance());
        verify(logApiCallRepository).save(any(LogApiCall.class));
    }

    // 场景：余额不足 | 输入：余额0.5 单价1 | 预期：402 且用户余额不改
    @Test
    void should_reject_when_insufficient_balance() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setBalance(new BigDecimal("0.50"));
        when(sysUserRepository.findByIdAndDeleteFlag(1L, LogActions.DELETE_FLAG_NORMAL)).thenReturn(Optional.of(user));
        when(configService.getUnitPrice()).thenReturn(new BigDecimal("1.00"));
        when(logApiCallRepository.save(any(LogApiCall.class))).thenAnswer(inv -> inv.getArgument(0));

        BusinessException ex = assertThrows(BusinessException.class, () -> billingService.chargeOnce(1L, 9L));
        assertEquals(ErrorCodes.INSUFFICIENT_BALANCE, ex.getCode());
        assertEquals(new BigDecimal("0.50"), user.getBalance());
        verify(sysUserRepository, never()).save(any(SysUser.class));
    }
}
