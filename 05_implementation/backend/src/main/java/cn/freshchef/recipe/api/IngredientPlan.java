package cn.freshchef.recipe.api;

import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.util.List;

/** 按目标份数缩放后的菜谱用料计划（供 shopping 与扣减预览使用）。 */
public record IngredientPlan(Long recipeId, String title, Integer baseServings, Integer targetServings,
                             List<Item> items) {

    public record Item(Long dictId, String name, BigDecimal quantity, Unit unit, boolean mainIngredient) {
    }
}
