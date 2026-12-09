package cn.freshchef.common.domain;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 audit_log（详细设计第 3 章 AuditLog）。 */
@Getter
@Setter
@TableName(value = "audit_log")
public class AuditLog extends BaseEntity {

    /** 匿名失败登录允许 operatorId 为空（与 id、operatorId、traceId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 匿名失败登录允许 operatorId 为空（与 id、operatorId、traceId 共用说明） */
    private Long operatorId;

    /** 匿名失败登录允许 operatorId 为空（与 id、operatorId、traceId 共用说明） */
    private String traceId;

    /** 动作、对象、脱敏前后值（与 action、target、beforeValue、afterValue 共用说明） */
    private String action;

    /** 动作、对象、脱敏前后值（与 action、target、beforeValue、afterValue 共用说明） */
    private String target;

    /** 动作、对象、脱敏前后值（与 action、target、beforeValue、afterValue 共用说明） */
    private String beforeValue;

    /** 动作、对象、脱敏前后值（与 action、target、beforeValue、afterValue 共用说明） */
    private String afterValue;

    /** 结果与时间；只允许追加和查询（与 result、occurredAt 共用说明） */
    private String result;

    /** 结果与时间；只允许追加和查询（与 result、occurredAt 共用说明） */
    private LocalDateTime occurredAt;
}
