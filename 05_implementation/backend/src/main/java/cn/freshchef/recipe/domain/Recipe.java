package cn.freshchef.recipe.domain;

import java.util.List;
import cn.freshchef.common.domain.AuditStatus;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.RecipeSource;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Getter;
import lombok.Setter;

/** 对应表 recipe（详细设计第 3 章 Recipe）。 */
@Getter
@Setter
@TableName(value = "recipe", autoResultMap = true)
public class Recipe extends BaseEntity {

    /** 用户投稿作者或官方维护者（与 recipeId、authorId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long recipeId;

    /** 用户投稿作者或官方维护者（与 recipeId、authorId 共用说明） */
    private Long authorId;

    /** 步骤与最多三张图片对象键（与 title、steps、imageKeys 共用说明） */
    private String title;

    /** 步骤与最多三张图片对象键（与 title、steps、imageKeys 共用说明） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> steps;

    /** 步骤与最多三张图片对象键（与 title、steps、imageKeys 共用说明） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> imageKeys;

    /** 菜谱分类标签（与品类无关，U25）与烹饪时长（与 tags、cookTimeMinutes 共用说明） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> tags;

    /** 菜谱分类标签（与品类无关，U25）与烹饪时长（与 tags、cookTimeMinutes 共用说明） */
    private Integer cookTimeMinutes;

    /** 基准份数默认 2；官方或投稿（与 servings、source、auditStatus 共用说明） */
    private Integer servings;

    /** 基准份数默认 2；官方或投稿（与 servings、source、auditStatus 共用说明） */
    private RecipeSource source;

    /** 基准份数默认 2；官方或投稿（与 servings、source、auditStatus 共用说明） */
    private AuditStatus auditStatus;

    /** 精选、处理原因与乐观锁（与 isFeatured、rejectReason、version 共用说明） */
    private Boolean isFeatured;

    /** 精选、处理原因与乐观锁（与 isFeatured、rejectReason、version 共用说明） */
    private String rejectReason;

    /** 精选、处理原因与乐观锁（与 isFeatured、rejectReason、version 共用说明） */
    @Version
    private Integer version;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
