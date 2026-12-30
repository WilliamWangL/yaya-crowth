package com.yaya.growth.admin;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端模块权限目录：键与 admin-web 路由 meta.perm 一一对应。
 */
public record AdminPermission(String key, String label, String group) {

    public static final String ALL = "*";

    public static final List<AdminPermission> CATALOG = List.of(
            new AdminPermission("dashboard", "数据概览", "工作台"),
            new AdminPermission("recipes", "食谱审核", "内容运营"),
            new AdminPermission("products", "商品管理", "商品与联盟"),
            new AdminPermission("orders", "联盟订单与返利", "商品与联盟"),
            new AdminPermission("withdrawals", "提现审核", "商品与联盟"),
            new AdminPermission("standards", "标准与配置", "系统"),
            new AdminPermission("audit", "审计日志", "系统"),
            new AdminPermission("admins", "账号管理", "系统"),
            new AdminPermission("roles", "角色权限", "系统"));

    public static final Set<String> KEYS = CATALOG.stream()
            .map(AdminPermission::key).collect(Collectors.toUnmodifiableSet());
}