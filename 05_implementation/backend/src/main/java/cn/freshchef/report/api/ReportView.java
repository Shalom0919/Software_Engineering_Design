package cn.freshchef.report.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 月报视图（API-RPT-01）：当月经 ledger 与 inventory 实时计算，往月读取归档。
 * 分母为 0 的指标为空，不用零伪装为有效统计（详细设计 6.8）。
 */
@Getter
@Setter
public class ReportView {

    private String month;
    private Boolean archived;
    private LocalDateTime archivedAt;
    private BigDecimal totalCost;
    private BigDecimal foodCost;
    private BigDecimal nonFoodCost;
    private BigDecimal wasteCost;
    private BigDecimal costWasteRate;
    private BigDecimal utilRate;
    private BigDecimal timelyRate;
    private BigDecimal score;
    private List<CategoryMetric> categories;
    private List<String> notes;
    private List<AdviceView> advices;
}
