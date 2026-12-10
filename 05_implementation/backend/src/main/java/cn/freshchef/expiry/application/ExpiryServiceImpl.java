package cn.freshchef.expiry.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.JobCommand;
import cn.freshchef.common.api.JobLease;
import cn.freshchef.common.api.JobRunService;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.JobStatus;
import cn.freshchef.expiry.api.ExpiryService;
import cn.freshchef.expiry.api.ExpirySummary;
import cn.freshchef.inventory.api.BatchProgress;
import cn.freshchef.inventory.api.FoodSnapshot;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.notify.api.ExpiryMessage;
import cn.freshchef.notify.api.NotificationPage;
import cn.freshchef.notify.api.NotificationQuery;
import cn.freshchef.notify.api.NotificationService;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.profile.api.ReminderTarget;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.stereotype.Service;

/** 临期状态迁移（J1）、每分钟提醒（J2）、启动补偿与临期汇总服务（详细设计 4.2.3、6.4）。 */
@Service
public class ExpiryServiceImpl implements ExpiryService {

    private static final String JOB_J1 = "J1";

    private final InventoryService inventoryService;
    private final ProfileService profileService;
    private final NotificationService notificationService;
    private final JobRunService jobRunService;
    private final Clock clock;
    private final AtomicBoolean reminding = new AtomicBoolean(false);

    public ExpiryServiceImpl(InventoryService inventoryService,
                             ProfileService profileService,
                             NotificationService notificationService,
                             JobRunService jobRunService,
                             Clock clock) {
        this.inventoryService = inventoryService;
        this.profileService = profileService;
        this.notificationService = notificationService;
        this.jobRunService = jobRunService;
        this.clock = clock;
    }

    @Override
    public void migrateDay(LocalDate day) {
        JobLease lease = jobRunService.beginJob(new JobCommand(JOB_J1, day));
        if (lease == null) {
            return;
        }
        try {
            BatchProgress progress = inventoryService.transitBatch(day);
            String summary = "fridge=" + progress.fridgeUpdated()
                    + ",freezer=" + progress.freezerUpdated()
                    + ",ambient=" + progress.ambientUpdated()
                    + ",total=" + progress.totalUpdated();
            jobRunService.finishJob(lease, JobStatus.SUCCESS, summary);
        } catch (RuntimeException e) {
            jobRunService.finishJob(lease, JobStatus.FAILED, e.getMessage());
            throw e;
        }
    }

    @Override
    public void remindDue(LocalDateTime now) {
        if (!reminding.compareAndSet(false, true)) {
            return;
        }
        try {
            LocalDate today = now.toLocalDate();
            Long cursor = null;
            while (true) {
                Page<ReminderTarget> page = profileService.findDue(today, now.toLocalTime(), cursor);
                if (page.list().isEmpty()) {
                    break;
                }
                for (ReminderTarget target : page.list()) {
                    List<String> urgentNames = inventoryService.listAvailable(target.userId()).stream()
                            .filter(s -> s.status() == FoodStatus.URGENT)
                            .map(FoodSnapshot::name)
                            .toList();
                    if (!urgentNames.isEmpty()) {
                        notificationService.notifyExpiry(
                                new ExpiryMessage(target.userId(), today, urgentNames.size(), urgentNames));
                    }
                    cursor = target.userId();
                }
            }
        } finally {
            reminding.set(false);
        }
    }

    @Override
    public void recover(LocalDateTime now) {
        migrateDay(now.toLocalDate());
        remindDue(now);
    }

    @Override
    public ExpirySummary summarize(Actor actor) {
        List<FoodSnapshot> snapshots = inventoryService.listAvailable(actor.userId());
        List<ExpirySummary.Item> urgentItems = new ArrayList<>();
        List<ExpirySummary.Item> nearItems = new ArrayList<>();
        List<ExpirySummary.Item> overdueItems = new ArrayList<>();
        for (FoodSnapshot s : snapshots) {
            switch (s.status()) {
                case URGENT -> urgentItems.add(new ExpirySummary.Item(
                        s.foodId(), s.name(), s.storageZone(), s.expireDate(), s.remainingDays(), null));
                case NEAR -> nearItems.add(new ExpirySummary.Item(
                        s.foodId(), s.name(), s.storageZone(), s.expireDate(), s.remainingDays(), null));
                case OVERDUE -> overdueItems.add(new ExpirySummary.Item(
                        s.foodId(), s.name(), s.storageZone(), s.expireDate(), s.remainingDays(), s.overdueDays()));
                default -> { }
            }
        }

        LocalDate today = LocalDate.now(clock);
        NotificationQuery unreadQuery = new NotificationQuery();
        unreadQuery.setUnreadOnly(true);
        unreadQuery.setPage(1);
        unreadQuery.setSize(20);
        NotificationPage unread = notificationService.list(actor, unreadQuery);
        boolean unreadExpiryNotice = unread.list().stream()
                .anyMatch(n -> n.createdAt() != null
                        && n.createdAt().toLocalDate().equals(today)
                        && n.title() != null
                        && n.title().contains("临期"));

        return new ExpirySummary(
                nearItems.size(), urgentItems.size(), overdueItems.size(),
                urgentItems, nearItems, overdueItems, unreadExpiryNotice);
    }
}
