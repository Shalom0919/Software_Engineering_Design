package cn.freshchef.notify.domain;

import cn.freshchef.common.domain.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 msg_subscription（详细设计第 3 章 MsgSubscription）。 */
@Getter
@Setter
@TableName(value = "msg_subscription")
public class MsgSubscription extends BaseEntity {

    /** 由可信登录绑定事件同步收件人；不得接收任意客户端 OpenID（与 id、userId、templateId、openId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 由可信登录绑定事件同步收件人；不得接收任意客户端 OpenID（与 id、userId、templateId、openId 共用说明） */
    private Long userId;

    /** 由可信登录绑定事件同步收件人；不得接收任意客户端 OpenID（与 id、userId、templateId、openId 共用说明） */
    private String templateId;

    /** 由可信登录绑定事件同步收件人；不得接收任意客户端 OpenID（与 id、userId、templateId、openId 共用说明） */
    private String openId;

    /** 剩余授权与预留计数，防止并发超发（与 remainingCount、reservedCount 共用说明） */
    private Integer remainingCount;

    /** 剩余授权与预留计数，防止并发超发（与 remainingCount、reservedCount 共用说明） */
    private Integer reservedCount;
}
