package cn.freshchef.preentry.api;

import cn.freshchef.common.domain.Unit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * shopping 一键转入时传给 preentry 的来源项快照（内部契约，对应 API-SHOP-06）。
 * preentry 据此建立 SHOPPING_LIST 批次；同一组来源项重复提交返回已有批次。
 */
@Getter
@Setter
public class ShoppingBatchCommand {

    @NotNull
    private Long userId;

    @NotEmpty
    @Valid
    private List<ItemSnapshot> items;

    /** 来源清单项快照；只带转批所需字段。 */
    @Getter
    @Setter
    public static class ItemSnapshot {

        @NotNull
        private Long itemId;

        @NotNull
        private String ingredientName;

        private BigDecimal quantity;

        private Unit unit;
    }
}
