package cn.freshchef.sysadmin.api;

import cn.freshchef.auth.api.AccountSummary;
import java.util.List;

/** 账号列表（API-SYS-01）：分页结果，附当前临时锁定数与封禁数。 */
public record AccountPage(List<AccountSummary> list, long total, long lockedCount, long bannedCount) {
}
