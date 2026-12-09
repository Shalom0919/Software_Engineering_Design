package cn.freshchef.inventory.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FlowType;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 consumption_log（详细设计第 3 章 ConsumptionLog）。 */
@Getter
@Setter
@TableName(value = "consumption_log")
public class ConsumptionLog extends BaseEntity {

    /** 用户与库存批次（与 logId、userId、foodId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long logId;

    /** 用户与库存批次（与 logId、userId、foodId 共用说明） */
    private Long userId;

    /** 用户与库存批次（与 logId、userId、foodId 共用说明） */
    private Long foodId;

    /** 冗余词条与品类快照，加速耗速与月报聚合（与 dictId、category 共用说明） */
    private Long dictId;

    /** 冗余词条与品类快照，加速耗速与月报聚合（与 dictId、category 共用说明） */
    private Category category;

    /** CONSUME / WASTE */
    private FlowType actionType;

    /** 本次基本单位数量、标准份数、冻结浪费金额（与 quantity、portionRatio、wasteAmount 共用说明） */
    private BigDecimal quantity;

    /** 本次基本单位数量、标准份数、冻结浪费金额（与 quantity、portionRatio、wasteAmount 共用说明） */
    private BigDecimal portionRatio;

    /** 本次基本单位数量、标准份数、冻结浪费金额（与 quantity、portionRatio、wasteAmount 共用说明） */
    private BigDecimal wasteAmount;

    /** 本次消耗区间天数与当时人数（与 usedDays、householdSize 共用说明） */
    private Integer usedDays;

    /** 本次消耗区间天数与当时人数（与 usedDays、householdSize 共用说明） */
    private Integer householdSize;

    /** 操作幂等键与规范化请求摘要；同键异参返回 409（10003）（与 operationId、requestDigest 共用说明） */
    private String operationId;

    /** 操作幂等键与规范化请求摘要；同键异参返回 409（10003）（与 operationId、requestDigest 共用说明） */
    private String requestDigest;

    /** 流转发生时间，月报归属依据 */
    private LocalDateTime occurredAt;

    /** 统计快照，避免后续修改污染旧流水（与 priceSnapshot、warnedSnapshot、expireDateSnapshot 共用说明） */
    private BigDecimal priceSnapshot;

    /** 统计快照，避免后续修改污染旧流水（与 priceSnapshot、warnedSnapshot、expireDateSnapshot 共用说明） */
    private Boolean warnedSnapshot;

    /** 统计快照，避免后续修改污染旧流水（与 priceSnapshot、warnedSnapshot、expireDateSnapshot 共用说明） */
    private LocalDate expireDateSnapshot;
}
