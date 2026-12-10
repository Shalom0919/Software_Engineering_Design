package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.StorageZone;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** 修改食材信息命令（API-INV-05）。 */
@Getter
@Setter
public class FoodUpdateCommand {

    private Long foodId;

    @Size(min = 1, max = 20)
    private String name;

    private Category category;

    private StorageZone storageZone;

    private LocalDate expireDate;

    @DecimalMin(value = "0")
    private BigDecimal price;
}
