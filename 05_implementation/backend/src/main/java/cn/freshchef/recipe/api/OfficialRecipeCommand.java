package cn.freshchef.recipe.api;

import cn.freshchef.common.domain.Unit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 新增或修改官方菜谱命令（API-RCP-09、10）。 */
@Getter
@Setter
public class OfficialRecipeCommand {

    /** 修改时由路径填入（API-RCP-10）。 */
    private Long recipeId;

    /** 修改时必填，乐观锁版本号。 */
    private Integer version;

    @NotBlank
    @Size(min = 2, max = 30)
    private String title;

    private List<@NotBlank @Size(max = 20) String> tags;

    @Min(1)
    @Max(10)
    private Integer servings;

    @Min(1)
    private Integer cookTimeMinutes;

    @NotEmpty
    @Valid
    private List<IngredientInput> ingredients;

    @NotEmpty
    private List<@NotBlank String> steps;

    /** 对象键列表，至多 3 张（业务层超限返回 11001）。 */
    private List<@NotBlank String> imageKeys;

    /** true 直接发布，缺省存为草稿。 */
    private Boolean publish;

    @Getter
    @Setter
    public static class IngredientInput {

        @NotBlank
        @Size(max = 64)
        private String name;

        @DecimalMin("0.01")
        private BigDecimal quantity;

        private Unit unit;

        @NotNull
        private Boolean mainIngredient;
    }
}
