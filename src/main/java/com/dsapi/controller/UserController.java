package com.dsapi.controller;

import com.dsapi.dto.ApiResponse;
import com.dsapi.dto.ChangeBalanceRequest;
import com.dsapi.dto.ChangePasswordRequest;
import com.dsapi.dto.CreateUserRequest;
import com.dsapi.dto.UpdateRoleRequest;
import com.dsapi.dto.UserView;
import com.dsapi.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理接口。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<List<UserView>> list() {
        return ApiResponse.ok(userService.listUsers());
    }

    @PostMapping
    public ApiResponse<UserView> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(userService.createUser(request));
    }

    @PutMapping("/{id}/role")
    public ApiResponse<UserView> updateRole(@PathVariable("id") Long id,
                                            @Valid @RequestBody UpdateRoleRequest request) {
        return ApiResponse.ok(userService.updateRole(id, request));
    }

    @PutMapping("/{id}/password")
    public ApiResponse<Void> changePassword(@PathVariable("id") Long id,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        userService.softDelete(id);
        return ApiResponse.ok();
    }

    @PutMapping("/{id}/balance")
    public ApiResponse<UserView> changeBalance(@PathVariable("id") Long id,
                                               @Valid @RequestBody ChangeBalanceRequest request) {
        return ApiResponse.ok(userService.changeBalance(id, request));
    }
}
