package cn.freshchef.notify.api;

import java.time.LocalDateTime;
import java.util.List;

/** 站内通知分页与未读数视图（API-NTF-01）。 */
public record NotificationPage(List<Item> list, long total, long unreadCount) {

    public record Item(Long id, String title, String content, boolean read, LocalDateTime createdAt) {
    }
}
