package cn.freshchef.notify.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.notify.api.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    /**
     * API-NTF-01 站内通知列表（用户 · I1 · UC-06、UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.7 节对应接口。
     */
    @GetMapping("/api/v1/notify/notifications")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listNotifications() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-NTF-01 站内通知列表");
    }

    /**
     * API-NTF-02 标记通知已读（用户 · I1 · UC-06）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.7 节对应接口。
     */
    @PutMapping("/api/v1/notify/notifications/{id}/read")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> markRead(@PathVariable Long id) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-NTF-02 标记通知已读");
    }

    /**
     * API-NTF-03 查询订阅授权次数（用户 · I1 · UC-06）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.7 节对应接口。
     */
    @GetMapping("/api/v1/notify/subscriptions")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> subscriptionQuota() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-NTF-03 查询订阅授权次数");
    }

    /**
     * API-NTF-04 登记订阅授权（用户 · I1 · UC-06）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.7 节对应接口。
     */
    @PostMapping("/api/v1/notify/subscriptions")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> registerGrant() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-NTF-04 登记订阅授权");
    }
}
