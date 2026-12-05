package com.dsapi.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 更新全局配置请求。
 */
public class UpdateConfigRequest {

    @NotNull(message = "unitPrice 不能为空")
    @DecimalMin(value = "0.00", message = "unitPrice 必须大于等于0")
    private BigDecimal unitPrice;

    @NotNull(message = "giftBalance 不能为空")
    @DecimalMin(value = "0.00", message = "giftBalance 必须大于等于0")
    private BigDecimal giftBalance;

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getGiftBalance() {
        return giftBalance;
    }

    public void setGiftBalance(BigDecimal giftBalance) {
        this.giftBalance = giftBalance;
    }
}
