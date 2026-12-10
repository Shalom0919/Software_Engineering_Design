package cn.freshchef.common.api;

import cn.freshchef.common.domain.ConfigValueType;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统参数快照（概要设计表 sysconfig_keys 的 10 个参数）：{@code list} 用于 API-SYS-03～05 返回，
 * 业务模块用 {@link #intValue(String)} 读取类型化取值。
 */
public record ConfigSnapshot(List<Item> list) {

    public static final String MAX_LOGIN_ATTEMPTS = "maxLoginAttempts";
    public static final String LOCK_DURATION_MINUTES = "lockDurationMinutes";
    public static final String FRIDGE_NEAR_DAYS = "fridgeNearDays";
    public static final String FRIDGE_URGENT_DAYS = "fridgeUrgentDays";
    public static final String FREEZER_NEAR_DAYS = "freezerNearDays";
    public static final String FREEZER_URGENT_DAYS = "freezerUrgentDays";
    public static final String LLM_DAILY_LIMIT = "llmDailyLimit";
    public static final String AUDIT_RETENTION_DAYS = "auditRetentionDays";
    public static final String PRE_ENTRY_ARCHIVE_DAYS = "preEntryArchiveDays";
    public static final String RECEIPT_IMAGE_RETENTION_DAYS = "receiptImageRetentionDays";

    public record Item(String configKey, String configValue, ConfigValueType valueType,
                       String description, LocalDateTime updatedAt) {
    }

    /** 取整数参数；键必须是上面 10 个常量之一。 */
    public int intValue(String key) {
        return list.stream()
                .filter(i -> i.configKey().equals(key))
                .findFirst()
                .map(i -> Integer.parseInt(i.configValue()))
                .orElseThrow(() -> new IllegalStateException("system_config 缺少参数 " + key));
    }
}
