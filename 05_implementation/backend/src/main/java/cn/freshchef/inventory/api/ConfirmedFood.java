package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 预录入已复核食材入库命令（跨模块内部契约：preentry 确认批次同事务调用 acceptConfirmed）。
 * preEntryItemId 作为 food_item 唯一来源键防重复入库，并透传给 ledger 记食品账。
 */
public record ConfirmedFood(
        Long userId,
        Long preEntryItemId,
        Long dictId,
        String name,
        Category category,
        StorageZone storageZone,
        BigDecimal quantity,
        Unit unit,
        BigDecimal price,
        LocalDate purchaseDate,
        LocalDate expireDate) {
}
