package cn.freshchef.integration.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.PreEntrySource;
import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 条码与账单网关的候选数据（概要设计 5.2 字段表）。
 * 条码查询填条码字段；账单列表填 bills；账单明细填 billRef、items 等。网关不写任何业务表。
 */
@Getter
@Setter
public class BillPayload {

    /** （1）条码查询结果。 */
    private String name;
    private String brand;
    private ItemType itemType;
    private Category categoryHint;
    private Unit unit;
    private BigDecimal netContent;
    private BigDecimal refPrice;
    private Integer shelfLifeDays;

    /** （2）账单列表。 */
    private List<Bill> bills;

    /** （3）账单明细。 */
    private String billRef;
    private PreEntrySource channel;
    private String merchant;
    private LocalDateTime paidAt;
    private LocalDate purchaseDate;
    private BigDecimal totalAmount;
    private Integer itemCount;
    private List<Item> items;

    /** 账单摘要（bills[] 元素）。 */
    @Getter
    @Setter
    public static class Bill {

        private String billRef;
        private String merchant;
        private LocalDateTime paidAt;
        private BigDecimal totalAmount;
        private Integer itemCount;
    }

    /** 账单商品行（items[] 元素）；amount 为负表示优惠、找零等非商品行。 */
    @Getter
    @Setter
    public static class Item {

        private String rawName;
        private BigDecimal quantity;
        private Unit unit;
        private BigDecimal amount;
    }
}
