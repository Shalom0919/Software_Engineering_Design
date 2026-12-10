package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 消耗扣减命令（API-INV-06，详细设计 5.3）。 */
@Getter
@Setter
public class ConsumeCommand {

    private Long foodId;

    @NotBlank
    @Size(max = 64)
    private String operationId;

    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal quantity;

    private Unit unit;

    private Boolean useAll;
}
