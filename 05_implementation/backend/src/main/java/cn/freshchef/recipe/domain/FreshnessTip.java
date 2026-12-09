package cn.freshchef.recipe.domain;

import cn.freshchef.common.domain.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 freshness_tip（详细设计第 3 章 FreshnessTip）。 */
@Getter
@Setter
@TableName(value = "freshness_tip")
public class FreshnessTip extends BaseEntity {

    /** 字典关联可空（与 id、dictId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 字典关联可空（与 id、dictId 共用说明） */
    private Long dictId;

    /** 内容管理员维护；仅发布内容可匿名读取（与 title、content、published 共用说明） */
    private String title;

    /** 内容管理员维护；仅发布内容可匿名读取（与 title、content、published 共用说明） */
    private String content;

    /** 内容管理员维护；仅发布内容可匿名读取（与 title、content、published 共用说明） */
    private Boolean published;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
