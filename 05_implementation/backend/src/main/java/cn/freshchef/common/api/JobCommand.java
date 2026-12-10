package cn.freshchef.common.api;

import java.time.LocalDate;

/**
 * 开始一次定时任务运行。
 *
 * @param jobKey       任务编码 J1～J4
 * @param businessDate 逻辑业务日（J3 记每月 1 日）
 */
public record JobCommand(String jobKey, LocalDate businessDate) {
}
