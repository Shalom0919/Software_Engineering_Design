package cn.freshchef.preentry.api;

import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 已确认日用品明细（API-PRE-09 list 元素）。 */
@Getter
@Setter
public class NonFoodItemView {

    private Long preId;
    private String rawName;
    private BigDecimal quantity;
    private Unit unit;
    private BigDecimal price;
    private LocalDateTime confirmedAt;
}
