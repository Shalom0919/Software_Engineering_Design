package cn.freshchef.shopping.api;

import cn.freshchef.common.domain.ShoppingSource;
import cn.freshchef.common.domain.ShoppingStatus;
import cn.freshchef.common.domain.Unit;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 采购清单项展示视图（API-SHOP-01、02、03、05、09）。 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShoppingView {

    private Long itemId;
    private String ingredientName;
    private BigDecimal quantity;
    private Unit unit;
    private ShoppingStatus buyStatus;
    private ShoppingSource source;
    private Boolean merged;
    private Boolean zero;
}
