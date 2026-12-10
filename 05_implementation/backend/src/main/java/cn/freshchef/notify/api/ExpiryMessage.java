package cn.freshchef.notify.api;

import java.time.LocalDate;
import java.util.List;

/** 每日临期合并提醒命令（expiry J2 调用 NotificationService.notifyExpiry）。 */
public record ExpiryMessage(Long userId, LocalDate businessDate, int urgentCount, List<String> foodNames) {
}
