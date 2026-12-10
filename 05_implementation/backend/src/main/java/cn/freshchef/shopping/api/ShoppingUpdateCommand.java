package cn.freshchef.shopping.api;

import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 修改或删除采购清单项命令（API-SHOP-05、07）。 */
@Getter
@Setter
public class ShoppingUpdateCommand {

    /** 由路径填入。 */
    private Long itemId;

    @DecimalMin("0.01")
    private BigDecimal quantity;

    private Unit unit;

    /** true 表示置 REMOVED（API-SHOP-07）。 */
    private boolean remove;
}
