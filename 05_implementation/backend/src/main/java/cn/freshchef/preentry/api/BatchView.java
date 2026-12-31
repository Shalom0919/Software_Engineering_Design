package cn.freshchef.preentry.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.PreEntrySource;
import cn.freshchef.common.domain.PreEntryStatus;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 批次视图（API-PRE-01、03、05、06 返回；也用于 API-SHOP-06 的转入结果）。 */
@Getter
@Setter
public class BatchView {

    private Long batchId;
    private PreEntrySource source;
    private LocalDate purchaseDate;
    private BigDecimal totalAmount;
    private BigDecimal itemsAmount;
    private Boolean totalWarning;
    private Boolean totalReviewed;
    private Integer filteredCount;
    private LocalDateTime confirmedAt;
    private List<ItemView> items;

    /** 预录入条目视图（API-PRE-03 items 元素）。 */
    @Getter
    @Setter
    public static class ItemView {

        private Long preId;
        private String rawName;
        private ItemType itemType;
        private Category category;
        private BigDecimal quantity;
        private Unit unit;
        private BigDecimal price;
        private StorageZone storageZone;
        private LocalDate expireDate;
        private BigDecimal confidence;
        private PreEntryStatus processStatus;
        private Boolean dictMatched;
    }
}
