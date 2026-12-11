package cn.freshchef.shopping.api;

import cn.freshchef.common.domain.ShoppingSource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 按菜谱加入采购清单命令（API-SHOP-03）。 */
@Getter
@Setter
public class FromRecipesCommand {

    @NotEmpty
    @Valid
    private List<RecipeSelection> recipes;

    /** RECIPE 买前选菜（缺省）/ MATCH_GAP 匹配缺料。 */
    private ShoppingSource source;

    /** true 时先扣除冰箱中已有的有效库存量。 */
    private Boolean deductStock;

    @Getter
    @Setter
    public static class RecipeSelection {

        @NotNull
        private Long recipeId;

        @Min(1)
        @Max(10)
        private Integer servings;
    }
}
