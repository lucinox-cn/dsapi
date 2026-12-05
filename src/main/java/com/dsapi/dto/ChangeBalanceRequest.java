package com.dsapi.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 变更余额请求。
 */
public class ChangeBalanceRequest {

    @NotBlank(message = "mode 不能为空")
    private String mode;

    @NotNull(message = "amount 不能为空")
    @DecimalMin(value = "0.00", message = "amount 必须大于等于0")
    private BigDecimal amount;

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
