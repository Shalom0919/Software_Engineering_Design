package cn.freshchef.common.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 job_run_log（详细设计第 3 章 JobRunLog）。 */
@Getter
@Setter
@TableName(value = "job_run_log")
public class JobRunLog extends BaseEntity {

    /** 任务和逻辑业务日唯一（与 id、jobKey、businessDate 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 任务和逻辑业务日唯一（与 id、jobKey、businessDate 共用说明） */
    private String jobKey;

    /** 任务和逻辑业务日唯一（与 id、jobKey、businessDate 共用说明） */
    private LocalDate businessDate;

    /** 任务运行状态、分页进度、重试次数（与 status、cursor、attempt 共用说明） */
    private JobStatus status;

    /** 任务运行状态、分页进度、重试次数（与 status、cursor、attempt 共用说明） */
    private String cursor;

    /** 任务运行状态、分页进度、重试次数（与 status、cursor、attempt 共用说明） */
    private Integer attempt;

    /** 执行时间与脱敏结果摘要（与 startedAt、completedAt、summary 共用说明） */
    private LocalDateTime startedAt;

    /** 执行时间与脱敏结果摘要（与 startedAt、completedAt、summary 共用说明） */
    private LocalDateTime completedAt;

    /** 执行时间与脱敏结果摘要（与 startedAt、completedAt、summary 共用说明） */
    private String summary;
}
