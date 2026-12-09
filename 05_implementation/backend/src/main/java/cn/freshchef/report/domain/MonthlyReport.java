package cn.freshchef.report.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.report.api.CategoryMetric;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Getter;
import lombok.Setter;

/** 对应表 monthly_report（详细设计第 3 章 MonthlyReport）。 */
@Getter
@Setter
@TableName(value = "monthly_report", autoResultMap = true)
public class MonthlyReport extends BaseEntity {

    /** 用户和月份唯一；YearMonth 映射月份首日（与 reportId、userId、reportMonth 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long reportId;

    /** 用户和月份唯一；YearMonth 映射月份首日（与 reportId、userId、reportMonth 共用说明） */
    private Long userId;

    /** 用户和月份唯一；YearMonth 映射月份首日（与 reportId、userId、reportMonth 共用说明） */
    private YearMonth reportMonth;

    /** 双轨支出与浪费金额（与 totalCost、foodCost、nonFoodCost、wasteCost 共用说明） */
    private BigDecimal totalCost;

    /** 双轨支出与浪费金额（与 totalCost、foodCost、nonFoodCost、wasteCost 共用说明） */
    private BigDecimal foodCost;

    /** 双轨支出与浪费金额（与 totalCost、foodCost、nonFoodCost、wasteCost 共用说明） */
    private BigDecimal nonFoodCost;

    /** 双轨支出与浪费金额（与 totalCost、foodCost、nonFoodCost、wasteCost 共用说明） */
    private BigDecimal wasteCost;

    /** 无数据指标可空；展示百分比前保留四位（与 costWasteRate、utilRate、timelyRate、score 共用说明） */
    private BigDecimal costWasteRate;

    /** 无数据指标可空；展示百分比前保留四位（与 costWasteRate、utilRate、timelyRate、score 共用说明） */
    private BigDecimal utilRate;

    /** 无数据指标可空；展示百分比前保留四位（与 costWasteRate、utilRate、timelyRate、score 共用说明） */
    private BigDecimal timelyRate;

    /** 无数据指标可空；展示百分比前保留四位（与 costWasteRate、utilRate、timelyRate、score 共用说明） */
    private BigDecimal score;

    /** 品类明细与归档时点（与 categoryMetrics、archivedAt 共用说明） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<CategoryMetric> categoryMetrics;

    /** 品类明细与归档时点（与 categoryMetrics、archivedAt 共用说明） */
    private LocalDateTime archivedAt;
}
