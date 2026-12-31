package cn.freshchef.preentry.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.PreEntrySource;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 pre_entry_batch（详细设计第 3 章 PreEntryBatch）。 */
@Getter
@Setter
@TableName(value = "pre_entry_batch")
public class PreEntryBatch extends BaseEntity {

    /** 批次身份与归属（与 id、userId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 批次身份与归属（与 id、userId 共用说明） */
    private Long userId;

    /** 外部批次或用户导入请求标识（与 source、sourceRef 共用说明） */
    private PreEntrySource source;

    /** 外部批次或用户导入请求标识（与 source、sourceRef 共用说明） */
    private String sourceRef;

    /** 全批共用的购买日，未取得原单日期时由用户补填。 */
    private LocalDate purchaseDate;

    /** 原始总额可空；过滤行数（与 totalAmount、filteredCount 共用说明） */
    private BigDecimal totalAmount;

    /** 原始总额可空；过滤行数（与 totalAmount、filteredCount 共用说明） */
    private Integer filteredCount;

    /** 总额偏差告警与人工核对确认（与 totalWarning、totalReviewed 共用说明） */
    private Boolean totalWarning;

    /** 总额偏差告警与人工核对确认（与 totalWarning、totalReviewed 共用说明） */
    private Boolean totalReviewed;

    /** 确认时间与小票对象键均可空（与 confirmedAt、receiptObjectKey 共用说明） */
    private LocalDateTime confirmedAt;

    /** 确认时间与小票对象键均可空（与 confirmedAt、receiptObjectKey 共用说明） */
    private String receiptObjectKey;


    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
