package cn.freshchef.preentry.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** 修改预录入条目命令（API-PRE-05）：只提交要改的字段，REVIEW 条目核对后置 PENDING。 */
@Getter
@Setter
public class ReviseItemCommand {

    @NotNull
    private Long batchId;

    @NotNull
    private Long preId;

    @Size(min = 1, max = 128)
    private String rawName;

    private Category category;

    /** 食材与日用品双轨切换。 */
    private ItemType itemType;

    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal quantity;

    private Unit unit;

    @DecimalMin(value = "0")
    private BigDecimal price;

    /** 食材入库前必须齐全。 */
    private StorageZone storageZone;

    private LocalDate expireDate;

    /** true 表示用户已逐条核对。 */
    private Boolean reviewed;
}
