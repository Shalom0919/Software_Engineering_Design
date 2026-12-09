package cn.freshchef.report.application;

import cn.freshchef.report.api.ReportService;
import java.time.Clock;
import java.time.YearMonth;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** J3 每月 1 日 02:00 归档上月月报并生成次月减量建议（详细设计 6.8）。 */
@Component
@ConditionalOnProperty(prefix = "freshchef.jobs", name = "enabled", havingValue = "true")
public class ReportJobs {

    private final ReportService reportService;
    private final Clock clock;

    public ReportJobs(ReportService reportService, Clock clock) {
        this.reportService = reportService;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 2 1 * *", zone = "Asia/Shanghai")
    public void archiveLastMonth() {
        reportService.archiveAll(YearMonth.now(clock).minusMonths(1));
    }
}
