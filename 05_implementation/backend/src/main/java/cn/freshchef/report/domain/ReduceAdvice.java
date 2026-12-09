package cn.freshchef.report.domain;

import java.math.BigDecimal;
import java.time.YearMonth;
import cn.freshchef.common.domain.AdviceStatus;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Category;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 reduce_advice（详细设计第 3 章 ReduceAdvice）。 */
@Getter
@Setter
@TableName(value = "reduce_advice")
public class ReduceAdvice extends BaseEntity {

    /** 建议适用月份（与 id、userId、applicableMonth 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 建议适用月份（与 id、userId、applicableMonth 共用说明） */
    private Long userId;

    /** 建议适用月份（与 id、userId、applicableMonth 共用说明） */
    private YearMonth applicableMonth;

    /** 默认系数 0.8；建议/应用/忽略（与 category、factor、status 共用说明） */
    private Category category;

    /** 默认系数 0.8；建议/应用/忽略（与 category、factor、status 共用说明） */
    private BigDecimal factor;

    /** 默认系数 0.8；建议/应用/忽略（与 category、factor、status 共用说明） */
    private AdviceStatus status;
}
