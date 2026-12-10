package cn.freshchef.auth.api;

import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.Role;
import java.time.LocalDateTime;

/** 账号凭证与风控字段（API-SYS-01 列表元素）；不含密码哈希与 OpenID。 */
public record AccountSummary(Long userId, String username, Role role, AccountStatus accountStatus,
                             LocalDateTime lockUntil, boolean wechatBound, LocalDateTime createdAt) {
}
