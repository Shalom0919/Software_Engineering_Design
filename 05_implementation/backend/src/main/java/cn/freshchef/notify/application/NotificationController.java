package cn.freshchef.notify.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.notify.api.GrantCommand;
import cn.freshchef.notify.api.NotificationPage;
import cn.freshchef.notify.api.NotificationQuery;
import cn.freshchef.notify.api.NotificationService;
import cn.freshchef.notify.api.SubscriptionView;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * NotificationController：承接 API-NTF-01～04（站内通知与订阅授权）。
 * 只做身份提取、参数校验与响应包装，业务在 NotificationService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    /** API-NTF-01 站内通知列表（用户 · I1 · UC-06、UC-12）。 */
    @GetMapping("/api/v1/notify/notifications")
    @RequireRoles({Role.USER})
    public ApiResponse<NotificationPage> listNotifications(@Valid @ModelAttribute NotificationQuery query) {
        return ApiResponse.ok(service.list(ActorContext.require(), query));
    }

    /** API-NTF-02 标记通知已读（用户 · I1 · UC-06）。 */
    @PutMapping("/api/v1/notify/notifications/{id}/read")
    @RequireRoles({Role.USER})
    public ApiResponse<Map<String, Long>> markRead(@PathVariable Long id) {
        Actor actor = ActorContext.require();
        service.markRead(actor, id);
        NotificationQuery q = new NotificationQuery();
        q.setPage(1);
        q.setSize(1);
        long unreadCount = service.list(actor, q).unreadCount();
        return ApiResponse.ok(Map.of("unreadCount", unreadCount));
    }

    /** API-NTF-03 查询订阅授权次数（用户 · I1 · UC-06）。 */
    @GetMapping("/api/v1/notify/subscriptions")
    @RequireRoles({Role.USER})
    public ApiResponse<SubscriptionView> subscriptionQuota() {
        return ApiResponse.ok(service.subscription(ActorContext.require()));
    }

    /** API-NTF-04 登记订阅授权（用户 · I1 · UC-06）。 */
    @PostMapping("/api/v1/notify/subscriptions")
    @RequireRoles({Role.USER})
    public ApiResponse<Map<String, Integer>> registerGrant(@Valid @RequestBody GrantCommand cmd) {
        Actor actor = ActorContext.require();
        service.registerGrant(actor, cmd);
        int remaining = service.subscription(actor).remainingCount();
        return ApiResponse.ok(Map.of("remainingCount", remaining));
    }
}
