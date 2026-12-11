package cn.freshchef.report.api;

import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 品类下钻（API-RPT-03）：购入、浪费与高频过期单品。 */
@Getter
@Setter
public class CategoryDetail {

    private BigDecimal purchaseAmount;
    private BigDecimal wasteAmount;
    private BigDecimal portionWasteRate;
    private List<TopWastedItem> topWasted;

    /** 高频过期单品（API-RPT-03 topWasted 元素）。 */
    @Getter
    @Setter
    public static class TopWastedItem {

        private String name;
        private Integer count;
        private BigDecimal wasteAmount;
    }
}
