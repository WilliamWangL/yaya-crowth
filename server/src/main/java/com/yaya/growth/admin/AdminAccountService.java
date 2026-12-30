package com.yaya.growth.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.admin.mapper.AdminRoleMapper;
import com.yaya.growth.admin.mapper.AdminUserMapper;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.security.CurrentAdmin;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 管理端账号与角色管理：仅超级管理员（或持有 admins/roles 权限的角色）可操作，
 * 接口层由 AdminPermissionInterceptor 统一鉴权。
 */
@Service
public class AdminAccountService {

    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_]{2,31}$");
    private static final Pattern ROLE_CODE = Pattern.compile("^[A-Z][A-Z0-9_]{1,23}$");
    private static final String SUPER = "SUPER_ADMIN";

    private final AdminUserMapper adminMapper;
    private final AdminRoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminAccountService(AdminUserMapper adminMapper,
                               AdminRoleMapper roleMapper,
                               PasswordEncoder passwordEncoder,
                               AuditService auditService) {
        this.adminMapper = adminMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /* ============ 账号 ============ */

    public PageResult<AdminRow> admins(String q, String role, String status, int page, int pageSize) {
        var query = Wrappers.<AdminUser>lambdaQuery()
                .orderByAsc(AdminUser::getId);
        if (role != null && !role.isBlank()) {
            query.eq(AdminUser::getRole, role.trim());
        }
        if (status != null && !status.isBlank()) {
            query.eq(AdminUser::getStatus, status.trim().toUpperCase());
        }
        if (q != null && !q.isBlank()) {
            String keyword = q.trim();
            query.and(wrapper -> wrapper.like(AdminUser::getUsername, keyword)
                    .or().like(AdminUser::getDisplayName, keyword));
        }
        IPage<AdminUser> result = adminMapper.selectPage(new Page<>(page, pageSize), query);
        Map<String, AdminRole> roles = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(AdminRole::getCode, Function.identity()));
        List<AdminRow> rows = result.getRecords().stream().map(admin -> {
            AdminRole r = roles.get(admin.getRole());
            return new AdminRow(admin.getId(), admin.getUsername(), admin.getDisplayName(),
                    admin.getRole(), r == null ? admin.getRole() : r.getName(),
                    admin.getStatus(), admin.getLastLoginAt(), admin.getCreatedAt());
        }).toList();
        return PageResult.of(rows, result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public AdminRow createAdmin(String username, String displayName, String password, String role) {
        String name = username == null ? "" : username.trim();
        if (!USERNAME.matcher(name).matches()) {
            throw BizException.badRequest("账号需以字母开头，3–32 位字母、数字或下划线");
        }
        String display = displayName == null ? "" : displayName.trim();
        if (display.isEmpty() || display.length() > 32) {
            throw BizException.badRequest("姓名必填且不超过 32 字");
        }
        checkPassword(password);
        AdminRole target = requireRole(role);
        if (adminMapper.selectCount(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getUsername, name)) > 0) {
            throw BizException.conflict("账号已存在");
        }
        AdminUser admin = new AdminUser();
        admin.setUsername(name);
        admin.setDisplayName(display);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(target.getCode());
        admin.setStatus("ACTIVE");
        adminMapper.insert(admin);
        auditService.record(CurrentAdmin.id(), "ADMIN_CREATE", "admin_user",
                String.valueOf(admin.getId()), "username=" + name + ", role=" + target.getCode());
        return rowOf(admin, target);
    }

    @Transactional
    public AdminRow updateAdmin(long id, String displayName, String role) {
        AdminUser admin = requireAdmin(id);
        String display = displayName == null ? "" : displayName.trim();
        if (display.isEmpty() || display.length() > 32) {
            throw BizException.badRequest("姓名必填且不超过 32 字");
        }
        AdminRole target = requireRole(role);
        if (id == CurrentAdmin.id() && !target.getCode().equals(admin.getRole())) {
            throw BizException.badRequest("不能修改自己的角色");
        }
        guardLastSuper(admin, target.getCode());
        admin.setDisplayName(display);
        admin.setRole(target.getCode());
        adminMapper.updateById(admin);
        auditService.record(CurrentAdmin.id(), "ADMIN_UPDATE", "admin_user", String.valueOf(id),
                "displayName=" + display + ", role=" + target.getCode());
        return rowOf(admin, target);
    }

    @Transactional
    public AdminRow updateStatus(long id, String status) {
        AdminUser admin = requireAdmin(id);
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!List.of("ACTIVE", "DISABLED").contains(normalized)) {
            throw BizException.badRequest("账号状态不合法");
        }
        if (id == CurrentAdmin.id()) {
            throw BizException.badRequest("不能停用自己的账号");
        }
        if ("DISABLED".equals(normalized)) {
            guardLastSuper(admin, admin.getRole());
        }
        admin.setStatus(normalized);
        adminMapper.updateById(admin);
        auditService.record(CurrentAdmin.id(), "ADMIN_STATUS", "admin_user", String.valueOf(id),
                "status=" + normalized);
        return rowOf(admin, requireRole(admin.getRole()));
    }

    @Transactional
    public void resetPassword(long id, String password) {
        AdminUser admin = requireAdmin(id);
        checkPassword(password);
        admin.setPasswordHash(passwordEncoder.encode(password));
        adminMapper.updateById(admin);
        auditService.record(CurrentAdmin.id(), "ADMIN_RESET_PWD", "admin_user", String.valueOf(id),
                "username=" + admin.getUsername());
    }

    @Transactional
    public void deleteAdmin(long id) {
        AdminUser admin = requireAdmin(id);
        if (id == CurrentAdmin.id()) {
            throw BizException.badRequest("不能删除自己的账号");
        }
        guardLastSuper(admin, null);
        adminMapper.deleteById(id);
        auditService.record(CurrentAdmin.id(), "ADMIN_DELETE", "admin_user", String.valueOf(id),
                "username=" + admin.getUsername());
    }

    /* ============ 角色 ============ */

    public List<RoleView> roles() {
        List<AdminRole> roles = roleMapper.selectList(Wrappers.<AdminRole>lambdaQuery()
                .orderByAsc(AdminRole::getId));
        Map<String, Long> counts = adminMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(AdminUser::getRole, Collectors.counting()));
        return roles.stream().map(role -> new RoleView(role.getId(), role.getCode(), role.getName(),
                role.getRemark(), Boolean.TRUE.equals(role.getBuiltin()),
                permissionsOf(role), counts.getOrDefault(role.getCode(), 0L),
                role.getCreatedAt())).toList();
    }

    @Transactional
    public RoleView createRole(String code, String name, String remark, List<String> permissions) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        if (!ROLE_CODE.matcher(normalized).matches()) {
            throw BizException.badRequest("角色编码需为大写字母开头的 2–24 位大写字母、数字或下划线");
        }
        String display = name == null ? "" : name.trim();
        if (display.isEmpty() || display.length() > 32) {
            throw BizException.badRequest("角色名称必填且不超过 32 字");
        }
        List<String> perms = checkPermissions(permissions);
        if (roleMapper.selectCount(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getCode, normalized)) > 0) {
            throw BizException.conflict("角色编码已存在");
        }
        AdminRole role = new AdminRole();
        role.setCode(normalized);
        role.setName(display);
        role.setRemark(remark == null ? "" : remark.trim());
        role.setBuiltin(false);
        role.setPermissions(String.join(",", perms));
        roleMapper.insert(role);
        auditService.record(CurrentAdmin.id(), "ROLE_CREATE", "admin_role", String.valueOf(role.getId()),
                "code=" + normalized + ", permissions=" + role.getPermissions());
        return new RoleView(role.getId(), role.getCode(), role.getName(), role.getRemark(), false,
                perms, 0L, role.getCreatedAt());
    }

    @Transactional
    public RoleView updateRole(long id, String name, String remark, List<String> permissions) {
        AdminRole role = requireRoleById(id);
        if (SUPER.equals(role.getCode())) {
            throw BizException.forbidden("内置超级管理员角色不可修改");
        }
        String display = name == null ? "" : name.trim();
        if (display.isEmpty() || display.length() > 32) {
            throw BizException.badRequest("角色名称必填且不超过 32 字");
        }
        List<String> perms = checkPermissions(permissions);
        role.setName(display);
        role.setRemark(remark == null ? "" : remark.trim());
        role.setPermissions(String.join(",", perms));
        roleMapper.updateById(role);
        auditService.record(CurrentAdmin.id(), "ROLE_UPDATE", "admin_role", String.valueOf(id),
                "code=" + role.getCode() + ", permissions=" + role.getPermissions());
        long members = adminMapper.selectCount(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getRole, role.getCode()));
        return new RoleView(role.getId(), role.getCode(), role.getName(), role.getRemark(),
                Boolean.TRUE.equals(role.getBuiltin()), perms, members, role.getCreatedAt());
    }

    @Transactional
    public void deleteRole(long id) {
        AdminRole role = requireRoleById(id);
        if (Boolean.TRUE.equals(role.getBuiltin())) {
            throw BizException.forbidden("内置角色不可删除");
        }
        long members = adminMapper.selectCount(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getRole, role.getCode()));
        if (members > 0) {
            throw BizException.conflict("该角色下仍有 " + members + " 个账号，请先调整账号角色");
        }
        roleMapper.deleteById(id);
        auditService.record(CurrentAdmin.id(), "ROLE_DELETE", "admin_role", String.valueOf(id),
                "code=" + role.getCode());
    }

    public List<AdminPermission> permissions() {
        return AdminPermission.CATALOG;
    }

    /* ============ 内部工具 ============ */

    public static List<String> permissionsOf(AdminRole role) {
        if (role == null || role.getPermissions() == null || role.getPermissions().isBlank()) {
            return List.of();
        }
        return Arrays.stream(role.getPermissions().split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public static boolean isSuper(AdminRole role) {
        return role != null && (SUPER.equals(role.getCode())
                || permissionsOf(role).contains(AdminPermission.ALL));
    }

    private AdminUser requireAdmin(long id) {
        AdminUser admin = adminMapper.selectById(id);
        if (admin == null) {
            throw BizException.notFound("管理员账号不存在");
        }
        return admin;
    }

    private AdminRole requireRole(String code) {
        AdminRole role = roleMapper.selectOne(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getCode, code == null ? "" : code.trim()));
        if (role == null) {
            throw BizException.badRequest("角色不存在");
        }
        return role;
    }

    private AdminRole requireRoleById(long id) {
        AdminRole role = roleMapper.selectById(id);
        if (role == null) {
            throw BizException.notFound("角色不存在");
        }
        return role;
    }

    private void checkPassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 32) {
            throw BizException.badRequest("密码长度需为 8–32 位");
        }
    }

    private List<String> checkPermissions(List<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            throw BizException.badRequest("至少选择一个权限");
        }
        List<String> perms = permissions.stream().distinct().toList();
        for (String perm : perms) {
            if (!AdminPermission.KEYS.contains(perm)) {
                throw BizException.badRequest("未知权限键：" + perm);
            }
        }
        return perms;
    }

    /** 目标账号离开超级管理员（改角色/停用/删除）时，保证仍留有可用的超管 */
    private void guardLastSuper(AdminUser admin, String nextRole) {
        if (!SUPER.equals(admin.getRole()) || SUPER.equals(nextRole)) {
            return;
        }
        long activeSupers = adminMapper.selectCount(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getRole, SUPER).eq(AdminUser::getStatus, "ACTIVE"));
        boolean targetActive = "ACTIVE".equals(admin.getStatus());
        if (targetActive && activeSupers <= 1) {
            throw BizException.badRequest("至少保留一个启用中的超级管理员");
        }
    }

    private AdminRow rowOf(AdminUser admin, AdminRole role) {
        return new AdminRow(admin.getId(), admin.getUsername(), admin.getDisplayName(),
                admin.getRole(), role == null ? admin.getRole() : role.getName(),
                admin.getStatus(), admin.getLastLoginAt(), admin.getCreatedAt());
    }

    public record AdminRow(Long id, String username, String displayName, String role, String roleName,
                           String status, LocalDateTime lastLoginAt, LocalDateTime createdAt) {
    }

    public record RoleView(Long id, String code, String name, String remark, boolean builtin,
                           List<String> permissions, long memberCount, LocalDateTime createdAt) {
    }
}