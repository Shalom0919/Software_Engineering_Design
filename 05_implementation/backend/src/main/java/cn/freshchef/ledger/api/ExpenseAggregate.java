package cn.freshchef.ledger.api;

import cn.freshchef.common.domain.Category;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 月度消费汇总（跨模块内部契约：供 report 实时计算月报与 J3 归档使用）。
 * categoryAmounts 按购买日期归月汇总各品类支出（含 HOUSEHOLD）。
 */
public record ExpenseAggregate(
        BigDecimal foodCost,
        BigDecimal nonFoodCost,
        BigDecimal totalCost,
        Map<Category, BigDecimal> categoryAmounts) {
}
