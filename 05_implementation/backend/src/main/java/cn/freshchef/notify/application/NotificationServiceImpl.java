package cn.freshchef.notify.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.PushResult;
import cn.freshchef.common.event.RecipientBound;
import cn.freshchef.integration.api.WechatGateway;
import cn.freshchef.notify.api.ExpiryMessage;
import cn.freshchef.notify.api.GrantCommand;
import cn.freshchef.notify.api.NotificationPage;
import cn.freshchef.notify.api.NotificationQuery;
import cn.freshchef.notify.api.NotificationService;
import cn.freshchef.notify.api.ResultMessage;
import cn.freshchef.notify.api.SubscriptionView;
import cn.freshchef.notify.domain.MsgSubscription;
import cn.freshchef.notify.domain.Notification;
import cn.freshchef.notify.domain.PushLog;
import cn.freshchef.notify.infrastructure.MsgSubscriptionMapper;
import cn.freshchef.notify.infrastructure.NotificationMapper;
import cn.freshchef.notify.infrastructure.PushLogMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** 站内通知、微信订阅授权与每日临期推送服务（详细设计 4.5.1、6.5）。 */
@Service
public class NotificationServiceImpl implements NotificationService {

    public static final String EXPIRY_TEMPLATE_ID = "EXPIRY_REMINDER";
    private static final int MAX_RETRIES = 2;
    private static final long RETRY_BUDGET_MS = 5_000L;

    private final NotificationMapper notificationMapper;
    private final MsgSubscriptionMapper subscriptionMapper;
    private final PushLogMapper pushLogMapper;
    private final WechatGateway wechatGateway;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final Set<String> grantRequests = ConcurrentHashMap.newKeySet();

    public NotificationServiceImpl(NotificationMapper notificationMapper,
                                   MsgSubscriptionMapper subscriptionMapper,
                                   PushLogMapper pushLogMapper,
                                   WechatGateway wechatGateway,
                                   TransactionTemplate transactionTemplate,
                                   Clock clock) {
        this.notificationMapper = notificationMapper;
        this.subscriptionMapper = subscriptionMapper;
        this.pushLogMapper = pushLogMapper;
        this.wechatGateway = wechatGateway;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void registerGrant(Actor actor, GrantCommand cmd) {
        String templateId = cmd.getTemplateId().trim();
        List<MsgSubscription> owned = subscriptionMapper.selectList(new LambdaQueryWrapper<MsgSubscription>()
                .eq(MsgSubscription::getUserId, actor.userId()));
        if (owned.isEmpty()) {
            throw new BizException(ErrorCode.WECHAT_NOT_BOUND);
        }
        String trustedOpenId = owned.get(0).getOpenId();
        MsgSubscription target = owned.stream()
                .filter(s -> templateId.equals(s.getTemplateId()))
                .findFirst()
                .orElseGet(() -> {
                    MsgSubscription created = new MsgSubscription();
                    created.setUserId(actor.userId());
                    created.setTemplateId(templateId);
                    created.setOpenId(trustedOpenId);
                    created.setRemainingCount(0);
                    subscriptionMapper.insert(created);
                    return created;
                });

        String dedupKey = actor.userId() + ":" + cmd.getRequestId().trim();
        if (!grantRequests.add(dedupKey)) {
            return;
        }
        if (Boolean.TRUE.equals(cmd.getAccepted())) {
            subscriptionMapper.update(null, new LambdaUpdateWrapper<MsgSubscription>()
                    .eq(MsgSubscription::getId, target.getId())
                    .setSql("remaining_count = remaining_count + 1")
                    .set(MsgSubscription::getUpdatedAt, LocalDateTime.now(clock)));
        }
    }

    @Override
    public void notifyExpiry(ExpiryMessage cmd) {
        if (cmd == null || cmd.userId() == null || cmd.businessDate() == null || cmd.urgentCount() <= 0) {
            return;
        }
        PushLog existing = pushLogMapper.selectOne(new LambdaQueryWrapper<PushLog>()
                .eq(PushLog::getUserId, cmd.userId())
                .eq(PushLog::getBusinessDate, cmd.businessDate()));
        if (existing != null) {
            return;
        }

        MsgSubscription sub = subscriptionMapper.selectOne(new LambdaQueryWrapper<MsgSubscription>()
                .eq(MsgSubscription::getUserId, cmd.userId())
                .eq(MsgSubscription::getTemplateId, EXPIRY_TEMPLATE_ID));
        boolean hasQuota = sub != null
                && sub.getOpenId() != null && !sub.getOpenId().isBlank()
                && sub.getRemainingCount() != null && sub.getRemainingCount() > 0;

        // 外部推送在数据库事务外执行：首次失败后 5 秒预算内最多重试 2 次（详细设计 6.5）
        PushResult result;
        int attempts;
        if (hasQuota) {
            Map<String, String> payload = buildTemplateData(cmd);
            attempts = 1;
            result = sendOnce(sub.getOpenId(), sub.getTemplateId(), payload);
            long retryDeadline = clock.millis() + RETRY_BUDGET_MS;
            while (result == PushResult.FAILED && attempts <= MAX_RETRIES && clock.millis() < retryDeadline) {
                attempts++;
                result = sendOnce(sub.getOpenId(), sub.getTemplateId(), payload);
            }
        } else {
            result = PushResult.NO_QUOTA;
            attempts = 0;
        }

        final PushResult finalResult = result;
        final int finalAttempts = attempts;
        transactionTemplate.executeWithoutResult(status -> {
            LocalDateTime now = LocalDateTime.now(clock);
            PushLog log = new PushLog();
            log.setUserId(cmd.userId());
            log.setBusinessDate(cmd.businessDate());
            log.setResult(finalResult);
            log.setAttempts(finalAttempts);
            log.setCompletedAt(now);
            try {
                pushLogMapper.insert(log);
            } catch (DuplicateKeyException e) {
                return;
            }

            if (finalResult == PushResult.SUCCESS) {
                subscriptionMapper.update(null, new LambdaUpdateWrapper<MsgSubscription>()
                        .eq(MsgSubscription::getId, sub.getId())
                        .gt(MsgSubscription::getRemainingCount, 0)
                        .setSql("remaining_count = remaining_count - 1")
                        .set(MsgSubscription::getUpdatedAt, now));
                return;
            }

            String summary = buildExpiryContent(cmd);
            saveResult(new ResultMessage(
                    cmd.userId(),
                    "EXPIRY:" + cmd.businessDate(),
                    "今日有 " + cmd.urgentCount() + " 项临期食材待处理",
                    summary));
        });
    }

    @Override
    @Transactional
    public void saveResult(ResultMessage cmd) {
        if (cmd == null || cmd.userId() == null || cmd.businessKey() == null || cmd.businessKey().isBlank()
                || cmd.title() == null || cmd.content() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通知内容不完整");
        }
        Notification existing = notificationMapper.selectOne(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, cmd.userId())
                .eq(Notification::getBusinessKey, cmd.businessKey()));
        if (existing != null) {
            return;
        }
        Notification row = new Notification();
        row.setUserId(cmd.userId());
        row.setBusinessKey(cmd.businessKey());
        row.setTitle(cmd.title());
        row.setContent(cmd.content());
        try {
            notificationMapper.insert(row);
        } catch (DuplicateKeyException ignored) {
            // 同一 userId + businessKey 重复写入时幂等忽略
        }
    }

    @Override
    @EventListener
    @Transactional
    public void onRecipientBound(RecipientBound event) {
        if (event == null || event.userId() == null) {
            return;
        }
        if (event.openId() == null || event.openId().isBlank()) {
            subscriptionMapper.delete(new LambdaQueryWrapper<MsgSubscription>()
                    .eq(MsgSubscription::getUserId, event.userId()));
            return;
        }
        List<MsgSubscription> existing = subscriptionMapper.selectList(new LambdaQueryWrapper<MsgSubscription>()
                .eq(MsgSubscription::getUserId, event.userId()));
        if (existing.isEmpty()) {
            MsgSubscription created = new MsgSubscription();
            created.setUserId(event.userId());
            created.setTemplateId(EXPIRY_TEMPLATE_ID);
            created.setOpenId(event.openId());
            created.setRemainingCount(0);
            subscriptionMapper.insert(created);
        } else {
            subscriptionMapper.update(null, new LambdaUpdateWrapper<MsgSubscription>()
                    .eq(MsgSubscription::getUserId, event.userId())
                    .set(MsgSubscription::getOpenId, event.openId())
                    .set(MsgSubscription::getUpdatedAt, LocalDateTime.now(clock)));
        }
    }

    @Override
    @Transactional
    public void markRead(Actor actor, Long notificationId) {
        Notification row = notificationMapper.selectById(notificationId);
        if (row == null || !row.getUserId().equals(actor.userId())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (row.getReadAt() == null) {
            notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                    .eq(Notification::getId, row.getId())
                    .set(Notification::getReadAt, LocalDateTime.now(clock)));
        }
    }

    @Override
    public NotificationPage list(Actor actor, NotificationQuery query) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, actor.userId())
                .isNull(query.isUnreadOnly(), Notification::getReadAt)
                .orderByDesc(Notification::getCreatedAt, Notification::getId);
        var page = notificationMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(query.getPage(), query.getSize()),
                wrapper);
        long unreadCount = notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, actor.userId())
                .isNull(Notification::getReadAt));
        List<NotificationPage.Item> items = page.getRecords().stream()
                .map(n -> new NotificationPage.Item(
                        n.getId(), n.getTitle(), n.getContent(), n.getReadAt() != null, n.getCreatedAt()))
                .toList();
        return new NotificationPage(items, page.getTotal(), unreadCount);
    }

    @Override
    public SubscriptionView subscription(Actor actor) {
        MsgSubscription row = subscriptionMapper.selectOne(new LambdaQueryWrapper<MsgSubscription>()
                .eq(MsgSubscription::getUserId, actor.userId())
                .eq(MsgSubscription::getTemplateId, EXPIRY_TEMPLATE_ID));
        if (row != null) {
            return new SubscriptionView(row.getTemplateId(), row.getRemainingCount());
        }
        List<MsgSubscription> any = subscriptionMapper.selectList(new LambdaQueryWrapper<MsgSubscription>()
                .eq(MsgSubscription::getUserId, actor.userId()));
        if (!any.isEmpty()) {
            return new SubscriptionView(any.get(0).getTemplateId(), any.get(0).getRemainingCount());
        }
        return new SubscriptionView(EXPIRY_TEMPLATE_ID, 0);
    }

    private PushResult sendOnce(String openId, String templateId, Map<String, String> payload) {
        try {
            PushResult result = wechatGateway.sendSubscribe(openId, templateId, payload);
            return result == null ? PushResult.FAILED : result;
        } catch (RuntimeException e) {
            return PushResult.FAILED;
        }
    }

    private static Map<String, String> buildTemplateData(ExpiryMessage cmd) {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("thing1", buildWechatFoodTitle(cmd));
        data.put("date2", cmd.businessDate().toString());
        data.put("thing3", "请优先食用避免浪费");
        return data;
    }

    private static String buildWechatFoodTitle(ExpiryMessage cmd) {
        List<String> names = cmd.foodNames() == null ? List.of() : cmd.foodNames();
        if (names.isEmpty()) {
            return "临期食材 " + cmd.urgentCount() + " 项";
        }
        String first = names.get(0);
        if (cmd.urgentCount() == 1) {
            return first.length() <= 20 ? first : first.substring(0, 20);
        }
        String suffix = "等 " + cmd.urgentCount() + " 项";
        int maxFirst = Math.max(1, 20 - suffix.length());
        String head = first.length() <= maxFirst ? first : first.substring(0, maxFirst);
        return head + suffix;
    }

    private static String buildExpiryContent(ExpiryMessage cmd) {
        List<String> names = cmd.foodNames() == null ? List.of() : cmd.foodNames();
        if (names.isEmpty()) {
            return "冰箱中有 " + cmd.urgentCount() + " 项食材即将到期，请及时查看并优先食用。";
        }
        String preview = String.join("、", names.subList(0, Math.min(5, names.size())));
        String suffix = names.size() > 5 ? " 等 " + cmd.urgentCount() + " 项食材" : "（共 " + cmd.urgentCount() + " 项）";
        return preview + suffix + "即将到期，请及时处理。";
    }
}
