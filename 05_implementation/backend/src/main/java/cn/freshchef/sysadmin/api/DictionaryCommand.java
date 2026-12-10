package cn.freshchef.sysadmin.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * 新增或修改字典项（API-SYS-07、08）。dictId 由控制器取自路径，为空表示新增。
 * 食材（FOOD）的品类须为 10 个食材品类之一且必填默认分区与基本单位；非食材（NON_FOOD）品类固定为 HOUSEHOLD。
 */
@Getter
@Setter
public class DictionaryCommand {

    @JsonIgnore
    private Long dictId;

    @NotBlank
    @Size(max = 20)
    private String stdName;

    @NotNull
    private ItemType itemType;

    @NotNull
    private Category category;

    private StorageZone defaultZone;

    @Min(1)
    @Max(365)
    private Integer fridgeDefaultDays;

    @Min(1)
    @Max(365)
    private Integer freezerDefaultDays;

    @Min(1)
    @Max(365)
    private Integer ambientDefaultDays;

    private Unit baseUnit;

    @DecimalMin("0")
    @Digits(integer = 8, fraction = 4)
    private BigDecimal dailyRatePerPerson;
}
