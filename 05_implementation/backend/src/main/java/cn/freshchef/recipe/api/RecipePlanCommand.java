package cn.freshchef.recipe.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 菜谱用料与扣减预览命令（API-RCP-06、RecipeService.ingredients）。 */
@Getter
@Setter
public class RecipePlanCommand {

    @NotNull
    private Long recipeId;

    @Min(1)
    @Max(10)
    private Integer servings;
}
