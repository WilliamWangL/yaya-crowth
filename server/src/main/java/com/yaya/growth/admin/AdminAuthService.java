package com.yaya.growth.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yaya.growth.admin.mapper.AdminRoleMapper;
import com.yaya.growth.admin.mapper.AdminUserMapper;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import com.yaya.growth.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminAuthService {

    private final AdminUserMapper adminMapper;
    private final AdminRoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AdminAuthService(AdminUserMapper adminMapper,
                            AdminRoleMapper roleMapper,
                            PasswordEncoder passwordEncoder,
                            JwtService jwtService,
                            AuditService auditService) {
        this.adminMapper = adminMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    public LoginResult login(String username, String password) {
        AdminUser admin = adminMapper.selectOne(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getUsername, username == null ? "" : username.trim()));
        if (admin == null || !"ACTIVE".equals(admin.getStatus())
                || password == null || !passwordEncoder.matches(password, admin.getPasswordHash())) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或密码不正确");
        }
        admin.setLastLoginAt(LocalDateTime.now());
        adminMapper.updateById(admin);
        JwtService.TokenPair pair = jwtService.issueAdmin(admin.getId(), admin.getUsername(), admin.getRole());
        auditService.record(admin.getId(), "ADMIN_LOGIN", "admin_user", String.valueOf(admin.getId()),
                "username=" + admin.getUsername());
        return new LoginResult(pair.accessToken(), pair.expiresIn(), toView(admin));
    }

    public AdminView me(long adminId) {
        AdminUser admin = adminMapper.selectById(adminId);
        if (admin == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return toView(admin);
    }

    private AdminView toView(AdminUser admin) {
        AdminRole role = roleMapper.selectOne(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getCode, admin.getRole()));
        return new AdminView(admin.getId(), admin.getUsername(), admin.getDisplayName(),
                admin.getRole(), role == null ? admin.getRole() : role.getName(),
                AdminAccountService.permissionsOf(role), admin.getLastLoginAt());
    }

    public record LoginResult(String accessToken, long expiresIn, AdminView admin) {
    }

    public record AdminView(Long id, String username, String displayName, String role, String roleName,
                            List<String> permissions, LocalDateTime lastLoginAt) {
    }
}
