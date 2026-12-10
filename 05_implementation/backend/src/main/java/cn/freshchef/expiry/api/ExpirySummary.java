package cn.freshchef.expiry.api;

import cn.freshchef.common.domain.StorageZone;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.util.List;

/** 临期预警汇总视图（API-EXP-01）。 */
public record ExpirySummary(
        int nearCount,
        int urgentCount,
        int overdueCount,
        List<Item> urgentItems,
        List<Item> nearItems,
        List<Item> overdueItems,
        boolean unreadExpiryNotice) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            Long foodId,
            String name,
            StorageZone storageZone,
            LocalDate expireDate,
            int remainingDays,
            Integer overdueDays) {
    }
}
