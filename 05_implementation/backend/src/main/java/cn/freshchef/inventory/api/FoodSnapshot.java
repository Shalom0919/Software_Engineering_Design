package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 公开库存快照（InventoryService.listAvailable 元素，供 recipe、shopping、aichef、expiry 使用）。
 * 仅含非终态食材；菜谱匹配与扣减应排除 OVERDUE，临期汇总按 NEAR/URGENT/OVERDUE 分组展示。
 */
public record FoodSnapshot(
        Long foodId,
        Long dictId,
        String name,
        Category category,
        StorageZone storageZone,
        BigDecimal quantity,
        Unit unit,
        LocalDate expireDate,
        FoodStatus status,
        Integer remainingDays,
        Integer overdueDays) {
}
