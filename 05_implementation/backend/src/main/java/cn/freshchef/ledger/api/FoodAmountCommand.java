package cn.freshchef.ledger.api;

import cn.freshchef.common.domain.Category;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 补录或修改食品账金额命令（跨模块内部契约：inventory 修改批次金额时同事务调用，U23）。
 * 若原账单不存在则按原 purchaseDate 补建。
 */
public record FoodAmountCommand(
        Long userId,
        Long foodId,
        Long preEntryItemId,
        Category category,
        BigDecimal amount,
        LocalDate purchaseDate) {
}
