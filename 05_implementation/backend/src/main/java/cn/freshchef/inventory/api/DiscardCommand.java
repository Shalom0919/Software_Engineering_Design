package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 过期丢弃命令（API-INV-07）。 */
@Getter
@Setter
public class DiscardCommand {

    private Long foodId;

    @NotBlank
    @Size(max = 64)
    private String operationId;

    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal quantity;

    private Unit unit;
}
