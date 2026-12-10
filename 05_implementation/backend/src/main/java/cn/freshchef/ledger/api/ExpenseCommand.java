package cn.freshchef.ledger.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 记账命令（跨模块内部契约：inventory 记食品账、preentry 记日用账）。
 * 同一食材或预录入条目由 foodId、preEntryItemId 唯一去重。
 */
public record ExpenseCommand(
        Long userId,
        Long foodId,
        Long preEntryItemId,
        ItemType expenseType,
        Category category,
        BigDecimal amount,
        LocalDate purchaseDate) {
}
