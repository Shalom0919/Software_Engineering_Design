package cn.freshchef.shopping.api;

import cn.freshchef.common.domain.AdviceStatus;
import cn.freshchef.common.domain.ShoppingSource;
import cn.freshchef.common.domain.ShoppingStatus;
import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.util.List;

/** 采购清单及当月提示（API-SHOP-01）。 */
public record ShoppingListResult(int householdSize, String adviceMonth, List<Item> items) {

    public record Item(Long itemId, String ingredientName, BigDecimal quantity, Unit unit,
                       ShoppingStatus buyStatus, ShoppingSource source, List<Recipe> recipes,
                       Integer estimatedDays, Integer shelfDays, boolean overstock, String shelfHint,
                       Advice advice) {
    }

    public record Recipe(Long recipeId, String title, BigDecimal contributionQuantity) {
    }

    public record Advice(Long adviceId, BigDecimal factor, AdviceStatus status, boolean defaultChecked) {
    }
}
