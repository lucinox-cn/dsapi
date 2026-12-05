package com.dsapi.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 修改角色请求。
 */
public class UpdateRoleRequest {

    @NotBlank(message = "角色不能为空")
    private String role;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
