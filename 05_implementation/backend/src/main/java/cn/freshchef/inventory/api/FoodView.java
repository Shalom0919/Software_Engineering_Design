package cn.freshchef.inventory.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * 食材库存视图（API-INV-01/04/05/09 及 acceptConfirmed 返回）。
 * 不同接口按需填充非空字段；expenseId 供手动入库与预录入确认取关联食品账编号。
 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FoodView {

    private Long foodId;
    private String name;
    private Category category;
    private StorageZone storageZone;
    private BigDecimal quantity;
    private BigDecimal initialQuantity;
    private BigDecimal remainingQuantity;
    private Unit unit;
    private BigDecimal price;
    private LocalDate purchaseDate;
    private LocalDate expireDate;
    private FoodStatus status;
    private Integer remainingDays;
    private Integer overdueDays;
    private Long expenseId;
}
