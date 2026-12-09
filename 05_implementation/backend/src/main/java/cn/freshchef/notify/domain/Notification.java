package cn.freshchef.notify.domain;

import java.time.LocalDateTime;
import cn.freshchef.common.domain.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 notification（详细设计第 3 章 Notification）。 */
@Getter
@Setter
@TableName(value = "notification")
public class Notification extends BaseEntity {

    /** 用户内唯一的业务键，避免重复站内通知（与 id、userId、businessKey 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户内唯一的业务键，避免重复站内通知（与 id、userId、businessKey 共用说明） */
    private Long userId;

    /** 用户内唯一的业务键，避免重复站内通知（与 id、userId、businessKey 共用说明） */
    private String businessKey;

    /** 显示文本与可空已读时间（与 title、content、readAt 共用说明） */
    private String title;

    /** 显示文本与可空已读时间（与 title、content、readAt 共用说明） */
    private String content;

    /** 显示文本与可空已读时间（与 title、content、readAt 共用说明） */
    private LocalDateTime readAt;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
