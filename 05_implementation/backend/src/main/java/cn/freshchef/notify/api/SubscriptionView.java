package cn.freshchef.notify.api;

/** 订阅授权余量视图（API-NTF-03）。 */
public record SubscriptionView(String templateId, int remainingCount) {
}
