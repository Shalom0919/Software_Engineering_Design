package cn.freshchef.notify.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.PushResult;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 push_log（详细设计第 3 章 PushLog）。 */
@Getter
@Setter
@TableName(value = "push_log")
public class PushLog extends BaseEntity {

    /** 每日合并通知的用户与日期（与 id、userId、businessDate 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 每日合并通知的用户与日期（与 id、userId、businessDate 共用说明） */
    private Long userId;

    /** 每日合并通知的用户与日期（与 id、userId、businessDate 共用说明） */
    private LocalDate businessDate;

    /** 投递标识、SUCCESS/FAILED/NO_QUOTA、尝试数（与 requestKey、result、attempts 共用说明） */
    private String requestKey;

    /** 投递标识、SUCCESS/FAILED/NO_QUOTA、尝试数（与 requestKey、result、attempts 共用说明） */
    private PushResult result;

    /** 投递标识、SUCCESS/FAILED/NO_QUOTA、尝试数（与 requestKey、result、attempts 共用说明） */
    private Integer attempts;

    /** 上游错误码与处理时间（与 providerCode、completedAt 共用说明） */
    private String providerCode;

    /** 上游错误码与处理时间（与 providerCode、completedAt 共用说明） */
    private LocalDateTime completedAt;
}
