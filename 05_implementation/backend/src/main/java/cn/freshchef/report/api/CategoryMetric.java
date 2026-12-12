package cn.freshchef.report.api;

import cn.freshchef.common.domain.Category;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 品类指标（API-RPT-01 categories[] 元素，也是 monthly_report.category_metrics 的 JSON 元素）。 */
@Getter
@Setter
public class CategoryMetric {

    private Category category;
    private BigDecimal purchaseAmount;
    private BigDecimal wasteAmount;
    private BigDecimal portionWasteRate;
    private Boolean overThreshold;
}
