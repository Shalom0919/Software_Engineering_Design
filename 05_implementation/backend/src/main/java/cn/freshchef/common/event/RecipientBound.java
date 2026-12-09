package cn.freshchef.common.event;

/**
 * 可信收件人更新：auth 绑定/解绑微信成功后发布，notify 据此更新订阅消息收件人映射。
 *
 * @param userId 用户编号
 * @param openId 绑定后的 OpenID；解绑时为 null（同时清零订阅次数）
 */
public record RecipientBound(Long userId, String openId) implements DomainEvent {
}
