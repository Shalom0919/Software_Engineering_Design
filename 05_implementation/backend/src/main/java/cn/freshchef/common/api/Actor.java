package cn.freshchef.common.api;

import cn.freshchef.common.domain.Role;

/**
 * 当前请求的身份。只由认证过滤器根据令牌构造；请求体里的 userId、role 一律忽略（详细设计 5.1）。
 *
 * @param userId         账号编号（管理员的 adminId 复用 userId）
 * @param role           角色
 * @param sessionVersion 会话版本栅栏，封禁、改密时递增以吊销旧令牌
 * @param traceId        本次请求的链路编号
 */
public record Actor(Long userId, Role role, Long sessionVersion, String traceId) {

    public boolean isAdmin() {
        return role == Role.CONTENT_ADMIN || role == Role.SYSTEM_ADMIN;
    }
}
