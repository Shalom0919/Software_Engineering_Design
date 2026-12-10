package cn.freshchef.profile.api;

import java.time.LocalTime;

/** 提醒候选（供 expiry 的 J2 使用）。 */
public record ReminderTarget(Long userId, LocalTime reminderTime) {
}
