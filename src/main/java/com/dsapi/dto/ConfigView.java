package com.dsapi.dto;

import java.math.BigDecimal;

/**
 * 配置视图。
 */
public class ConfigView {

    private BigDecimal unitPrice;
    private BigDecimal giftBalance;

    public ConfigView() {
    }

    public ConfigView(BigDecimal unitPrice, BigDecimal giftBalance) {
        this.unitPrice = unitPrice;
        this.giftBalance = giftBalance;
    }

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
