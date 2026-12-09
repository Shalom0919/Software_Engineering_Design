package cn.freshchef.community.domain;

import cn.freshchef.aichef.api.AiDish;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.FavoriteType;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Getter;
import lombok.Setter;

/** 对应表 recipe_favorite（详细设计第 3 章 RecipeFavorite）。 */
@Getter
@Setter
@TableName(value = "recipe_favorite", autoResultMap = true)
public class RecipeFavorite extends BaseEntity {

    /** 公开菜谱或 AI 菜品（与 id、userId、targetType 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 公开菜谱或 AI 菜品（与 id、userId、targetType 共用说明） */
    private Long userId;

    /** 公开菜谱或 AI 菜品（与 id、userId、targetType 共用说明） */
    private FavoriteType targetType;

    /** 按对象类型选择关联标识（与 recipeId、aiRecordId、dishKey 共用说明） */
    private Long recipeId;

    /** 按对象类型选择关联标识（与 recipeId、aiRecordId、dishKey 共用说明） */
    private Long aiRecordId;

    /** 按对象类型选择关联标识（与 recipeId、aiRecordId、dishKey 共用说明） */
    private String dishKey;

    /** AI 收藏保存独立快照；历史删除后仍可读取 */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private AiDish dishSnapshot;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
