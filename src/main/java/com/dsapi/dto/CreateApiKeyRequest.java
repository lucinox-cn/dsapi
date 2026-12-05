package com.dsapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 创建 API Key 请求。
 */
public class CreateApiKeyRequest {

    @NotBlank(message = "备注名不能为空")
    @Size(min = 1, max = 64, message = "备注名长度须为 1～64")
    private String name;
    private Long ownerUserId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(Long ownerUserId) {
        this.ownerUserId = ownerUserId;
    }
}
