package cn.freshchef.shopping.api;

import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 手动添加采购清单项命令（API-SHOP-02）。 */
@Getter
@Setter
public class ShoppingCommand {

    @NotBlank
    @Size(min = 1, max = 20)
    private String ingredientName;

    @DecimalMin("0.01")
    private BigDecimal quantity;

    private Unit unit;
}
