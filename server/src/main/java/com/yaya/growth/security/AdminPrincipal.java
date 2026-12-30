package com.yaya.growth.security;

/**
 * 管理端登录主体，与 C 端用户主体（Long userId）区分。
 */
public record AdminPrincipal(long id, String username, String role) {
}
