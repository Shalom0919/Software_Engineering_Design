package cn.freshchef.report.api;

import cn.freshchef.common.domain.AdviceStatus;
import cn.freshchef.common.domain.Category;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * 减量建议视图：API-RPT-01 advices[] 元素，也是 ReportService.advice 提供给 shopping 的对象
 * （API-SHOP-01 advice 字段）。APPLIED 的品类在前端默认勾选。
 */
@Getter
@Setter
public class AdviceView {

    private Long adviceId;
    private Category category;
    private BigDecimal factor;
    private AdviceStatus status;
    private Boolean defaultChecked;
}
