package cn.freshchef.notify.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.PushResult;
import cn.freshchef.common.event.RecipientBound;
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
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 站内通知、微信订阅授权与每日临期推送服务（详细设计 4.5.1、6.5）。 */
@Service
public class NotificationServiceImpl implements NotificationService {

    public static final String EXPIRY_TEMPLATE_ID = "EXPIRY_REMINDER";

    private final NotificationMapper notificationMapper;
    private final MsgSubscriptionMapper subscriptionMapper;
    private final PushLogMapper pushLogMapper;
    private final Clock clock;
    private final Set<String> grantRequests = ConcurrentHashMap.newKeySet();

    public NotificationServiceImpl(NotificationMapper notificationMapper,
                                   MsgSubscriptionMapper subscriptionMapper,
                                   PushLogMapper pushLogMapper,
                                   Clock clock) {
        this.notificationMapper = notificationMapper;
        this.subscriptionMapper = subscriptionMapper;
        this.pushLogMapper = pushLogMapper;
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
    @Transactional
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
        boolean hasQuota = sub != null && sub.getRemainingCount() != null && sub.getRemainingCount() > 0;

        LocalDateTime now = LocalDateTime.now(clock);
        PushLog log = new PushLog();
        log.setUserId(cmd.userId());
        log.setBusinessDate(cmd.businessDate());
        if (hasQuota) {
            // WechatGateway 订阅消息发送方法待 integration 补齐，当前按发送失败不扣次数并转站内处理（详细设计 6.5）
            log.setResult(PushResult.FAILED);
            log.setAttempts(1);
            log.setProviderCode("CHANNEL_NOT_READY");
        } else {
            log.setResult(PushResult.NO_QUOTA);
            log.setAttempts(0);
        }
        log.setCompletedAt(now);
        try {
            pushLogMapper.insert(log);
        } catch (DuplicateKeyException e) {
            return;
        }

        String summary = buildExpiryContent(cmd);
        saveResult(new ResultMessage(
                cmd.userId(),
                "EXPIRY:" + cmd.businessDate(),
                "今日有 " + cmd.urgentCount() + " 项临期食材待处理",
                summary));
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
