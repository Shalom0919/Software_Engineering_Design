package cn.freshchef.community.domain;

import java.time.LocalDateTime;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.TicketStatus;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Getter;
import lombok.Setter;

/** 对应表 report_ticket（详细设计第 3 章 ReportTicket）。 */
@Getter
@Setter
@TableName(value = "report_ticket")
public class ReportTicket extends BaseEntity {

    /** userId 对应举报人（与 ticketId、userId、recipeId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long ticketId;

    /** userId 对应举报人（与 ticketId、userId、recipeId 共用说明） */
    private Long userId;

    /** userId 对应举报人（与 ticketId、userId、recipeId 共用说明） */
    private Long recipeId;

    /** 原因、处理状态与说明（与 reason、ticketStatus、handleNote 共用说明） */
    private String reason;

    /** 原因、处理状态与说明（与 reason、ticketStatus、handleNote 共用说明） */
    private TicketStatus ticketStatus;

    /** 原因、处理状态与说明（与 reason、ticketStatus、handleNote 共用说明） */
    private String handleNote;

    /** 处理者、时间和乐观锁（与 handlerId、handledAt、version 共用说明） */
    private Long handlerId;

    /** 处理者、时间和乐观锁（与 handlerId、handledAt、version 共用说明） */
    private LocalDateTime handledAt;

    /** 处理者、时间和乐观锁（与 handlerId、handledAt、version 共用说明） */
    @Version
    private Integer version;
}
