package cn.freshchef.notify.api;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.event.RecipientBound;

/**
 * notify 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface NotificationService {

    /** 校验授权请求关联当前用户和模板；按请求标识去重增加授权次数，真实上游仍可能拒收。 */
    void registerGrant(Actor actor, GrantCommand cmd);

    /** 按用户/日期去重；有授权次数则发微信，成功后次数减 1，失败或无次数转站内，记录 push_log。 */
    void notifyExpiry(ExpiryMessage cmd);

    /** 业务事务内写站内通知；按业务键去重，避免审核重复通知。 */
    void saveResult(ResultMessage cmd);

    /** 消费 auth 发出的可信绑定事件，更新本模块订阅收件人映射。 */
    void onRecipientBound(RecipientBound event);

    /** 仅本人可读；重复已读操作幂等。 */
    void markRead(Actor actor, Long notificationId);

    /** 本人通知分页与未读数（API-NTF-01）。 */
    NotificationPage list(Actor actor, NotificationQuery query);

    /** 返回模板编号与剩余授权次数（API-NTF-03）。 */
    SubscriptionView subscription(Actor actor);
}
