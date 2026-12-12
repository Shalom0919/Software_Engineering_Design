package cn.freshchef.shopping.api;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** 转入预录入批次的已购清单项（API-SHOP-06）。 */
public record ShoppingTransferCommand(@NotEmpty List<@NotNull Long> itemIds) {
}
