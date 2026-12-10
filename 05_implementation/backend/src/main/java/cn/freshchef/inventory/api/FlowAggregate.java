package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 流转流水聚合视图（InventoryService.aggregateFlows 返回，供 report 月报与 shopping 耗速计算使用）。
 * month 非空时聚合该月流转指标（份数、浪费金额、临期挽救分子分母与品类明细）；
 * dictRates 按用户全部历史 CONSUME 流水统计单品人均日耗速（样本数不足 2 条时 dailyRatePerPerson 为空，调用方回退字典基准）。
 */
public record FlowAggregate(
        BigDecimal consumedPortions,
        BigDecimal wastedPortions,
        BigDecimal wasteCost,
        BigDecimal urgentQueuePortions,
        BigDecimal savedUrgentPortions,
        Map<Category, CategoryFlow> categories,
        Map<Long, ConsumptionRate> dictRates) {

    /** 单品类月度流转与高频过期单品（供 API-RPT-01、03 使用）。 */
    public record CategoryFlow(
            BigDecimal consumedPortions,
            BigDecimal wastedPortions,
            BigDecimal wasteAmount,
            List<TopWastedItem> topWasted) {
    }

    /** 高频过期单品统计项（API-RPT-03 topWasted 元素）。 */
    public record TopWastedItem(String name, int count, BigDecimal wasteAmount) {
    }

    /** 单品历史人均日耗速统计（供 shopping 现算 T_est，详细设计 6.7）。 */
    public record ConsumptionRate(Long dictId, Unit baseUnit, int sampleCount, BigDecimal dailyRatePerPerson) {
    }
}
