package cn.freshchef.ledger.api;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 按日消费汇总项（API-LEDG-01 days[] 元素）。
 */
public record DailyExpense(
        LocalDate date,
        BigDecimal foodAmount,
        BigDecimal nonFoodAmount,
        BigDecimal totalAmount) {
}
