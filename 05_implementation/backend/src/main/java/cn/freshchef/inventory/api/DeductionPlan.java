package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Unit;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 批量扣减计划（API-RCP-06/AI-06 预览返回，以及 API-RCP-07/AI-07 调用 inventory.consumePlan 的入参）。
 * 预览场景填充 skipped 及每行预览字段（ingredientName、needQuantity、foodName、expireDate、
 * availableQuantity、deductQuantity、unitMismatch）；确认扣减场景只传 operationId 与每行 foodId、quantity、unit。
 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DeductionPlan {

    @NotBlank
    @Size(max = 64)
    private String operationId;

    @NotEmpty
    @Valid
    private List<Line> lines;

    private List<String> skipped;

    @Getter
    @Setter
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Line {

        @NotNull
        private Long foodId;

        @DecimalMin(value = "0", inclusive = false)
        private BigDecimal quantity;

        @NotNull
        private Unit unit;

        private String ingredientName;
        private BigDecimal needQuantity;
        private String foodName;
        private LocalDate expireDate;
        private BigDecimal availableQuantity;
        private BigDecimal deductQuantity;
        private Boolean unitMismatch;

        public static Line forConsume(Long foodId, BigDecimal quantity, Unit unit) {
            Line line = new Line();
            line.setFoodId(foodId);
            line.setQuantity(quantity);
            line.setUnit(unit);
            return line;
        }

        public static Line forPreview(String ingredientName, BigDecimal needQuantity, Unit unit,
                                      Long foodId, String foodName, LocalDate expireDate,
                                      BigDecimal availableQuantity, BigDecimal deductQuantity,
                                      boolean unitMismatch) {
            Line line = new Line();
            line.setIngredientName(ingredientName);
            line.setNeedQuantity(needQuantity);
            line.setUnit(unit);
            line.setFoodId(foodId);
            line.setFoodName(foodName);
            line.setExpireDate(expireDate);
            line.setAvailableQuantity(availableQuantity);
            line.setDeductQuantity(deductQuantity);
            line.setUnitMismatch(unitMismatch);
            return line;
        }
    }
}
