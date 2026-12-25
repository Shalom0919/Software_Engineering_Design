package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** 手动入库命令（API-INV-04，详细设计 5.3）。 */
@Getter
@Setter
public class FoodCommand {

    @NotBlank
    @Size(min = 1, max = 20)
    private String name;

    @NotNull
    private Category category;

    @NotNull
    @DecimalMax("99999")
    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal quantity;

    @NotNull
    private Unit unit;

    @DecimalMax("99999")
    @DecimalMin(value = "0")
    private BigDecimal price;

    @NotNull
    private StorageZone storageZone;

    @NotNull
    private LocalDate purchaseDate;

    @NotNull
    private LocalDate expireDate;
}
