package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** 入库预估查询条件（API-INV-03）。 */
@Getter
@Setter
public class EstimateQuery {

    @NotBlank
    @Size(max = 64)
    private String name;

    private StorageZone storageZone;

    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal quantity;

    private Unit unit;

    private LocalDate purchaseDate;

    /** 手选日期用于计算剩余天数，不替换字典建议值。 */
    private LocalDate expireDate;
}
