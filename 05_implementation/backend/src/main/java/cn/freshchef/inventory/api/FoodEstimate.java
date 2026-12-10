package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.StorageZone;
import java.time.LocalDate;

/** 入库预估结果（API-INV-03）。 */
public record FoodEstimate(
        Long dictId,
        Category category,
        StorageZone storageZone,
        LocalDate suggestedExpireDate,
        Integer estimatedDays,
        boolean overstock,
        String hint) {
}
