package com.yaya.growth.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.admin.mapper.AdminUserMapper;
import com.yaya.growth.admin.mapper.GrowthStandardMapper;
import com.yaya.growth.admin.mapper.SysConfigMapper;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.audit.SysAuditLog;
import com.yaya.growth.audit.mapper.SysAuditLogMapper;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.security.CurrentAdmin;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminSystemService {

    private static final Set<String> STANDARD_STATUSES = Set.of("ENABLED", "PENDING", "DISABLED");

    private final GrowthStandardMapper standardMapper;
    private final SysConfigMapper configMapper;
    private final SysAuditLogMapper auditLogMapper;
    private final AdminUserMapper adminMapper;
    private final AuditService auditService;

    public AdminSystemService(GrowthStandardMapper standardMapper,
                              SysConfigMapper configMapper,
                              SysAuditLogMapper auditLogMapper,
                              AdminUserMapper adminMapper,
                              AuditService auditService) {
        this.standardMapper = standardMapper;
        this.configMapper = configMapper;
        this.auditLogMapper = auditLogMapper;
        this.adminMapper = adminMapper;
        this.auditService = auditService;
    }

    public List<GrowthStandard> standards() {
        return standardMapper.selectList(Wrappers.<GrowthStandard>lambdaQuery()
                .orderByDesc(GrowthStandard::getEffectiveDate)
                .orderByDesc(GrowthStandard::getId));
    }

    @Transactional
    public GrowthStandard updateStandardStatus(long standardId, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!STANDARD_STATUSES.contains(normalized)) {
            throw BizException.badRequest("标准状态不合法");
        }
        GrowthStandard standard = standardMapper.selectById(standardId);
        if (standard == null) {
            throw BizException.notFound("生长标准不存在");
        }
        standard.setStatus(normalized);
        standardMapper.updateById(standard);
        auditService.record(CurrentAdmin.id(), "STANDARD_STATUS", "growth_standard",
                String.valueOf(standardId), "status=" + normalized);
        return standard;
    }

    public List<SysConfig> configs() {
        return configMapper.selectList(Wrappers.<SysConfig>lambdaQuery().orderByAsc(SysConfig::getId));
    }

    @Transactional
    public SysConfig updateConfig(String key, String value) {
        SysConfig config = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getCfgKey, key));
        if (config == null) {
            throw BizException.notFound("配置项不存在");
        }
        config.setCfgValue(value);
        configMapper.updateById(config);
        auditService.record(CurrentAdmin.id(), "CONFIG_UPDATE", "sys_config", key,
                "value=" + (value == null ? "" : value));
        return config;
    }

    public PageResult<AuditRow> auditLogs(String q, String action, int page, int pageSize) {
        var query = Wrappers.<SysAuditLog>lambdaQuery()
                .orderByDesc(SysAuditLog::getCreatedAt)
                .orderByDesc(SysAuditLog::getId);
        if (action != null && !action.isBlank()) {
            query.eq(SysAuditLog::getAction, action.trim().toUpperCase());
        }
        if (q != null && !q.isBlank()) {
            String keyword = q.trim();
            query.and(wrapper -> wrapper.like(SysAuditLog::getResourceId, keyword)
                    .or().like(SysAuditLog::getDetail, keyword));
        }
        IPage<SysAuditLog> result = auditLogMapper.selectPage(new Page<>(page, pageSize), query);
        List<Long> adminIds = result.getRecords().stream()
                .map(SysAuditLog::getUserId).filter(Objects::nonNull).distinct().toList();
        Map<Long, AdminUser> admins = adminIds.isEmpty() ? Map.of()
                : adminMapper.selectBatchIds(adminIds).stream()
                .collect(Collectors.toMap(AdminUser::getId, Function.identity()));
        List<AuditRow> rows = result.getRecords().stream().map(log -> {
            AdminUser admin = log.getUserId() == null ? null : admins.get(log.getUserId());
            return new AuditRow(log.getId(), log.getUserId(),
                    admin == null ? null : admin.getDisplayName(), log.getAction(), log.getResource(),
                    log.getResourceId(), log.getDetail(), log.getIp(), log.getCreatedAt());
        }).toList();
        return PageResult.of(rows, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public record AuditRow(Long id, Long userId, String userName, String action, String resource,
                           String resourceId, String detail, String ip,
                           java.time.LocalDateTime createdAt) {
    }
}
