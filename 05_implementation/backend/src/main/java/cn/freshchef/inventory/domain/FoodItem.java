package cn.freshchef.inventory.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 food_item（详细设计第 3 章 FoodItem）。 */
@Getter
@Setter
@TableName(value = "food_item")
public class FoodItem extends BaseEntity {

    /** 用户私有；字典关联可空（与 foodId、userId、dictId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long foodId;

    /** 用户私有；字典关联可空（与 foodId、userId、dictId 共用说明） */
    private Long userId;

    /** 用户私有；字典关联可空（与 foodId、userId、dictId 共用说明） */
    private Long dictId;

    /** 本期恒为空，不进入 DTO */
    private Long familySpaceId;

    /** 用户校对后的名称与分区（与 name、category、storageZone 共用说明） */
    private String name;

    /** 用户校对后的名称与分区（与 name、category、storageZone 共用说明） */
    private Category category;

    /** 用户校对后的名称与分区（与 name、category、storageZone 共用说明） */
    private StorageZone storageZone;

    /** 当前余量、入库数量、批次总购买金额（与 quantity、initialQuantity、price 共用说明） */
    private BigDecimal quantity;

    /** 当前余量、入库数量、批次总购买金额（与 quantity、initialQuantity、price 共用说明） */
    private BigDecimal initialQuantity;

    /** 当前余量、入库数量、批次总购买金额（与 quantity、initialQuantity、price 共用说明） */
    private BigDecimal price;

    /** 统一基本单位；购买日确定记账月份（与 unit、expireDate、purchaseDate 共用说明） */
    private Unit unit;

    /** 统一基本单位；购买日确定记账月份（与 unit、expireDate、purchaseDate 共用说明） */
    private LocalDate expireDate;

    /** 统一基本单位；购买日确定记账月份（与 unit、expireDate、purchaseDate 共用说明） */
    private LocalDate purchaseDate;

    /** 终态不再迁移；超期天数由日期差计算（与 status、overdueDays 共用说明） */
    private FoodStatus status;

    /** 终态不再迁移；超期天数由日期差计算（与 status、overdueDays 共用说明） */
    private Integer overdueDays;

    /** 首次进入黄/红的时点与当时剩余份数占比，写入后不改（U28）（与 firstWarnedAt、firstWarnedRatio 共用说明） */
    private LocalDateTime firstWarnedAt;

    /** 首次进入黄/红的时点与当时剩余份数占比，写入后不改（U28）（与 firstWarnedAt、firstWarnedRatio 共用说明） */
    private BigDecimal firstWarnedRatio;

    /** 可空；唯一关联来源条目，防止重复入库 */
    private Long preEntryItemId;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
