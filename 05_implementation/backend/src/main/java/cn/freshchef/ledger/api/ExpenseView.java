package cn.freshchef.ledger.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 账单视图（LedgerService.record 返回，以及 API-LEDG-02 列表元素）。
 * origin 取值：MANUAL（手动入库）或 PRE_ENTRY（预录入确认）。
 */
public record ExpenseView(
        Long expenseId,
        ItemType expenseType,
        Category category,
        BigDecimal amount,
        LocalDate purchaseDate,
        String origin) {

    public static final String ORIGIN_MANUAL = "MANUAL";
    public static final String ORIGIN_PRE_ENTRY = "PRE_ENTRY";
}
