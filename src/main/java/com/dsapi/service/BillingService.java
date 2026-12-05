package com.dsapi.service;

import com.dsapi.constant.ErrorCodes;
import com.dsapi.constant.LogActions;
import com.dsapi.entity.LogApiCall;
import com.dsapi.entity.SysUser;
import com.dsapi.exception.BusinessException;
import com.dsapi.repository.LogApiCallRepository;
import com.dsapi.repository.SysUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * API 调用计费（仅对外 API）。
 */
@Service
public class BillingService {

    private final SysUserRepository sysUserRepository;
    private final LogApiCallRepository logApiCallRepository;
    private final ConfigService configService;

    public BillingService(SysUserRepository sysUserRepository,
                          LogApiCallRepository logApiCallRepository,
                          ConfigService configService) {
        this.sysUserRepository = sysUserRepository;
        this.logApiCallRepository = logApiCallRepository;
        this.configService = configService;
    }

    /**
     * 扣费一次单价；余额不足抛异常。
     *
     * @return requestId
     */
    @Transactional
    public String chargeOnce(Long userId, Long apiKeyId) {
        synchronized (("billing-" + userId).intern()) {
            SysUser user = sysUserRepository.findByIdAndDeleteFlag(userId, LogActions.DELETE_FLAG_NORMAL)
                    .orElseThrow(() -> new BusinessException(ErrorCodes.NOT_FOUND, "用户不存在"));
            BigDecimal price = configService.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal balance = user.getBalance() == null ? BigDecimal.ZERO : user.getBalance();
            if (balance.compareTo(price) < 0) {
                LogApiCall fail = new LogApiCall();
                fail.setUserId(userId);
                fail.setApiKeyId(apiKeyId);
                fail.setUnitPrice(price);
                fail.setBalanceAfter(balance);
                fail.setRequestId(UUID.randomUUID().toString().replace("-", ""));
                fail.setSuccessFlag(0);
                fail.setErrorMsg("余额不足");
                logApiCallRepository.save(fail);
                throw new BusinessException(ErrorCodes.INSUFFICIENT_BALANCE, "余额不足");
            }
            BigDecimal after = balance.subtract(price).setScale(2, RoundingMode.HALF_UP);
            user.setBalance(after);
            sysUserRepository.save(user);

            String requestId = UUID.randomUUID().toString().replace("-", "");
            LogApiCall call = new LogApiCall();
            call.setUserId(userId);
            call.setApiKeyId(apiKeyId);
            call.setUnitPrice(price);
            call.setBalanceAfter(after);
            call.setRequestId(requestId);
            call.setSuccessFlag(1);
            logApiCallRepository.save(call);
            return requestId;
        }
    }
}
