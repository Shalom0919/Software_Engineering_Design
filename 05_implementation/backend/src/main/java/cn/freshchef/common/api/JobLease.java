package cn.freshchef.common.api;

import java.time.LocalDate;

/** 任务租约：beginJob 成功时返回，结束时交回 finishJob。 */
public record JobLease(Long id, String jobKey, LocalDate businessDate, int attempt) {
}
