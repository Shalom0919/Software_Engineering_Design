package cn.freshchef.shopping.domain;

import java.math.BigDecimal;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.ShoppingSource;
import cn.freshchef.common.domain.ShoppingStatus;
import cn.freshchef.common.domain.Unit;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 shopping_item（详细设计第 3 章 ShoppingItem）。 */
@Getter
@Setter
@TableName(value = "shopping_item")
public class ShoppingItem extends BaseEntity {

    /** 用户与标准词条（与 itemId、userId、dictId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long itemId;

    /** 用户与标准词条（与 itemId、userId、dictId 共用说明） */
    private Long userId;

    /** 用户与标准词条（与 itemId、userId、dictId 共用说明） */
    private Long dictId;

    /** 无法换算的单位不合并（与 ingredientName、quantity、unit 共用说明） */
    private String ingredientName;

    /** 无法换算的单位不合并（与 ingredientName、quantity、unit 共用说明） */
    private BigDecimal quantity;

    /** 无法换算的单位不合并（与 ingredientName、quantity、unit 共用说明） */
    private Unit unit;

    /** 采购状态与来源（与 buyStatus、source 共用说明） */
    private ShoppingStatus buyStatus;

    /** 采购状态与来源（与 buyStatus、source 共用说明） */
    private ShoppingSource source;

    /** 可空；来源 AI 记录与当前转入批次（与 aiRecordId、preEntryBatchId 共用说明） */
    private Long aiRecordId;

    /** 可空；来源 AI 记录与当前转入批次（与 aiRecordId、preEntryBatchId 共用说明） */
    private Long preEntryBatchId;

    /** 离线勾选冲突检测；estimatedDays 只在视图计算 */
    private Long syncRevision;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
