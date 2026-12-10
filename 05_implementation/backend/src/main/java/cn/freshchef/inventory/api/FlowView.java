package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.FoodStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * 库存核销流水视图（API-INV-06/07/08 及 consumePlan / consumeRecipe 返回）。
 * wasteAmount 仅丢弃（API-INV-07）返回；foodId 供按菜谱/方案多批扣减组装批次状态列表。
 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FlowView {

    private Long logId;
    private Long foodId;
    private BigDecimal remainingQuantity;
    private BigDecimal wasteAmount;
    private FoodStatus status;
}
