package cn.freshchef.recipe.api;

import cn.freshchef.common.domain.Unit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 确认按菜谱扣减命令（API-RCP-07）。 */
@Getter
@Setter
public class RecipeConsumeCommand {

    /** 路径参数：菜谱编号。 */
    private Long recipeId;

    /** 幂等键，来自扣减预览。 */
    @NotBlank
    @Size(max = 64)
    private String operationId;

    /** 用户确认后的扣减行。 */
    @NotEmpty
    @Valid
    private List<Line> lines;

    @Getter
    @Setter
    public static class Line {

        @NotNull
        private Long foodId;

        @NotNull
        @DecimalMin(value = "0", inclusive = false)
        private BigDecimal quantity;

        @NotNull
        private Unit unit;
    }
}
