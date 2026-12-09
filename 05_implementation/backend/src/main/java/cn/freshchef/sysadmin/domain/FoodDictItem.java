package cn.freshchef.sysadmin.domain;

import java.math.BigDecimal;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 food_dict_item（详细设计第 3 章 FoodDictItem）。 */
@Getter
@Setter
@TableName(value = "food_dict_item")
public class FoodDictItem extends BaseEntity {

    /** 标准词条（与 dictId、stdName 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long dictId;

    /** 标准词条（与 dictId、stdName 共用说明） */
    private String stdName;

    /** 共用品类枚举（与 itemType、category 共用说明） */
    private ItemType itemType;

    /** 共用品类枚举（与 itemType、category 共用说明） */
    private Category category;

    /** 采购保质期参考分区 */
    private StorageZone defaultZone;

    /** 1～365；常温默认值允许缺省（与 fridgeDefaultDays、freezerDefaultDays、ambientDefaultDays 共用说明） */
    private Integer fridgeDefaultDays;

    /** 1～365；常温默认值允许缺省（与 fridgeDefaultDays、freezerDefaultDays、ambientDefaultDays 共用说明） */
    private Integer freezerDefaultDays;

    /** 1～365；常温默认值允许缺省（与 fridgeDefaultDays、freezerDefaultDays、ambientDefaultDays 共用说明） */
    private Integer ambientDefaultDays;

    /** 基本单位与四位小数人均日耗速（与 baseUnit、dailyRatePerPerson 共用说明） */
    private Unit baseUnit;

    /** 基本单位与四位小数人均日耗速（与 baseUnit、dailyRatePerPerson 共用说明） */
    private BigDecimal dailyRatePerPerson;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
