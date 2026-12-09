package cn.freshchef.expiry.application;

import cn.freshchef.expiry.api.ExpiryService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * J1 每日 00:05 临期迁移、J2 每分钟到点提醒，以及启动补偿（详细设计 6.4）。
 * 只在 {@code freshchef.jobs.enabled=true} 时注册；业务实现完成前保持关闭。
 */
@Component
@ConditionalOnProperty(prefix = "freshchef.jobs", name = "enabled", havingValue = "true")
public class ExpiryJobs {

    private final ExpiryService expiryService;
    private final Clock clock;

    public ExpiryJobs(ExpiryService expiryService, Clock clock) {
        this.expiryService = expiryService;
        this.clock = clock;
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Shanghai")
    public void migrateDaily() {
        expiryService.migrateDay(LocalDate.now(clock));
    }

    @Scheduled(cron = "0 * * * * *", zone = "Asia/Shanghai")
    public void remindEveryMinute() {
        expiryService.remindDue(LocalDateTime.now(clock));
    }

    /** 服务重启后 5 分钟内完成漏跑补偿，由 job_run_log 判定缺口。 */
    @EventListener(ApplicationReadyEvent.class)
    public void recoverOnStartup() {
        expiryService.recover(LocalDateTime.now(clock));
    }
}
