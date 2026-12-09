package cn.freshchef.preentry.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.PreEntryStatus;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 pre_entry_item（详细设计第 3 章 PreEntryItem）。 */
@Getter
@Setter
@TableName(value = "pre_entry_item")
public class PreEntryItem extends BaseEntity {

    /** 字典可空；条目归属批次（与 preId、userId、batchId、dictId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long preId;

    /** 字典可空；条目归属批次（与 preId、userId、batchId、dictId 共用说明） */
    private Long userId;

    /** 字典可空；条目归属批次（与 preId、userId、batchId、dictId 共用说明） */
    private Long batchId;

    /** 字典可空；条目归属批次（与 preId、userId、batchId、dictId 共用说明） */
    private Long dictId;

    /** 分类由用户最终确认（与 rawName、itemType、category 共用说明） */
    private String rawName;

    /** 分类由用户最终确认（与 rawName、itemType、category 共用说明） */
    private ItemType itemType;

    /** 分类由用户最终确认（与 rawName、itemType、category 共用说明） */
    private Category category;

    /** 数量、行总价、可空置信度（与 quantity、price、confidence 共用说明） */
    private BigDecimal quantity;

    /** 数量、行总价、可空置信度（与 quantity、price、confidence 共用说明） */
    private BigDecimal price;

    /** 数量、行总价、可空置信度（与 quantity、price、confidence 共用说明） */
    private BigDecimal confidence;

    /** 非食材允许无分区与到期日（与 unit、storageZone、expireDate 共用说明） */
    private Unit unit;

    /** 非食材允许无分区与到期日（与 unit、storageZone、expireDate 共用说明） */
    private StorageZone storageZone;

    /** 非食材允许无分区与到期日（与 unit、storageZone、expireDate 共用说明） */
    private LocalDate expireDate;

    /** REVIEW/PENDING/两个确认终态/DELETED */
    private PreEntryStatus processStatus;

    /** 来源清单项可空，通知携带该标识 */
    private Long shoppingItemId;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
