package com.yaya.growth.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaya.growth.admin.AdminAccountService;
import com.yaya.growth.admin.AdminRole;
import com.yaya.growth.admin.AdminUser;
import com.yaya.growth.admin.mapper.AdminRoleMapper;
import com.yaya.growth.admin.mapper.AdminUserMapper;
import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 管理端模块级鉴权：按 URL 前缀映射权限键，校验登录账号状态与角色权限。
 * 超级管理员（或权限含 *）放行；停用账号立即失效。
 */
@Component
public class AdminPermissionInterceptor implements HandlerInterceptor {

    private static final String PREFIX = "/api/v1/admin/";
    private static final Map<String, String> MODULE_PERMISSIONS = Map.ofEntries(
            Map.entry("dashboard", "dashboard"),
            Map.entry("recipes", "recipes"),
            Map.entry("products", "products"),
            Map.entry("platforms", "products"),
            Map.entry("affiliate-orders", "orders"),
            Map.entry("rebates", "orders"),
            Map.entry("withdrawals", "withdrawals"),
            Map.entry("standards", "standards"),
            Map.entry("configs", "standards"),
            Map.entry("audit-logs", "audit"),
            Map.entry("admins", "admins"),
            Map.entry("roles", "roles"),
            Map.entry("permissions", "roles"));

    private final AdminUserMapper adminMapper;
    private final AdminRoleMapper roleMapper;
    private final ObjectMapper objectMapper;

    public AdminPermissionInterceptor(AdminUserMapper adminMapper,
                                      AdminRoleMapper roleMapper,
                                      ObjectMapper objectMapper) {
        this.adminMapper = adminMapper;
        this.roleMapper = roleMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AdminPrincipal principal)) {
            return true;
        }
        AdminUser admin = adminMapper.selectById(principal.id());
        if (admin == null || !"ACTIVE".equals(admin.getStatus())) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    ErrorCode.UNAUTHORIZED, "账号已停用或不存在，请重新登录");
            return false;
        }
        AdminRole role = roleMapper.selectOne(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getCode, admin.getRole()));
        if (role == null) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.FORBIDDEN, "账号角色不存在");
            return false;
        }
        if (AdminAccountService.isSuper(role)) {
            return true;
        }
        String required = permissionFor(request.getRequestURI());
        List<String> permissions = AdminAccountService.permissionsOf(role);
        if (required == null || permissions.contains(required)) {
            return true;
        }
        writeError(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.FORBIDDEN,
                "当前角色无「" + required + "」模块权限");
        return false;
    }

    private String permissionFor(String uri) {
        if (uri == null || !uri.startsWith(PREFIX)) {
            return null;
        }
        String rest = uri.substring(PREFIX.length());
        int slash = rest.indexOf('/');
        String module = slash < 0 ? rest : rest.substring(0, slash);
        return MODULE_PERMISSIONS.get(module);
    }

    private void writeError(HttpServletResponse response, int status, ErrorCode errorCode, String message)
            throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(errorCode, message)));
    }
}