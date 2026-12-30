package com.yaya.growth.admin;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminAccountController {

    private final AdminAccountService accountService;

    public AdminAccountController(AdminAccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/admins")
    public ApiResponse<PageResult<AdminAccountService.AdminRow>> admins(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.ok(accountService.admins(q, role, status, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    @PostMapping("/admins")
    public ApiResponse<AdminAccountService.AdminRow> createAdmin(@RequestBody CreateAdminRequest request) {
        return ApiResponse.ok(accountService.createAdmin(request.username(), request.displayName(),
                request.password(), request.role()));
    }

    @PutMapping("/admins/{id}")
    public ApiResponse<AdminAccountService.AdminRow> updateAdmin(@PathVariable long id,
                                                                 @RequestBody UpdateAdminRequest request) {
        return ApiResponse.ok(accountService.updateAdmin(id, request.displayName(), request.role()));
    }

    @PatchMapping("/admins/{id}/status")
    public ApiResponse<AdminAccountService.AdminRow> updateStatus(@PathVariable long id,
                                                                  @RequestBody StatusRequest request) {
        return ApiResponse.ok(accountService.updateStatus(id, request.status()));
    }

    @PostMapping("/admins/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable long id, @RequestBody PasswordRequest request) {
        accountService.resetPassword(id, request.password());
        return ApiResponse.ok();
    }

    @DeleteMapping("/admins/{id}")
    public ApiResponse<Void> deleteAdmin(@PathVariable long id) {
        accountService.deleteAdmin(id);
        return ApiResponse.ok();
    }

    @GetMapping("/roles")
    public ApiResponse<List<AdminAccountService.RoleView>> roles() {
        return ApiResponse.ok(accountService.roles());
    }

    @PostMapping("/roles")
    public ApiResponse<AdminAccountService.RoleView> createRole(@RequestBody RoleRequest request) {
        return ApiResponse.ok(accountService.createRole(request.code(), request.name(),
                request.remark(), request.permissions()));
    }

    @PutMapping("/roles/{id}")
    public ApiResponse<AdminAccountService.RoleView> updateRole(@PathVariable long id,
                                                                @RequestBody RoleRequest request) {
        return ApiResponse.ok(accountService.updateRole(id, request.name(), request.remark(),
                request.permissions()));
    }

    @DeleteMapping("/roles/{id}")
    public ApiResponse<Void> deleteRole(@PathVariable long id) {
        accountService.deleteRole(id);
        return ApiResponse.ok();
    }

    @GetMapping("/permissions")
    public ApiResponse<List<AdminPermission>> permissions() {
        return ApiResponse.ok(accountService.permissions());
    }

    public record CreateAdminRequest(@NotBlank(message = "请输入账号") String username,
                                     @NotBlank(message = "请输入姓名") String displayName,
                                     @NotBlank(message = "请输入密码") String password,
                                     @NotBlank(message = "请选择角色") String role) {
    }

    public record UpdateAdminRequest(String displayName, String role) {
    }

    public record StatusRequest(String status) {
    }

    public record PasswordRequest(String password) {
    }

    public record RoleRequest(String code, String name, String remark, List<String> permissions) {
    }
}