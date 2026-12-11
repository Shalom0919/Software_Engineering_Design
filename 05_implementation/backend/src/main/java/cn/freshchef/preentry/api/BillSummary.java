package cn.freshchef.preentry.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 可同步账单摘要（API-PRE-08 list 元素），由 BillGateway 的候选数据映射而来。 */
@Getter
@Setter
public class BillSummary {

    private String billRef;
    private String merchant;
    private LocalDateTime paidAt;
    private BigDecimal totalAmount;
    private Integer itemCount;
    private Boolean imported;
}
