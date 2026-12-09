package cn.freshchef.preentry.application;

import cn.freshchef.preentry.api.PreEntryService;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** J4 每日 04:00 清理超期小票原图并归档已确认的预录入记录。 */
@Component
@ConditionalOnProperty(prefix = "freshchef.jobs", name = "enabled", havingValue = "true")
public class PreEntryJobs {

    private final PreEntryService preEntryService;
    private final Clock clock;

    public PreEntryJobs(PreEntryService preEntryService, Clock clock) {
        this.preEntryService = preEntryService;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Shanghai")
    public void cleanup() {
        preEntryService.archive(LocalDate.now(clock));
    }
}
