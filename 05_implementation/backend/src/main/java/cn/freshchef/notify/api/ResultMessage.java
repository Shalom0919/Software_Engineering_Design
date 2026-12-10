package cn.freshchef.notify.api;

/** 站内结果通知写入命令（按 userId + businessKey 去重）。 */
public record ResultMessage(Long userId, String businessKey, String title, String content) {
}
