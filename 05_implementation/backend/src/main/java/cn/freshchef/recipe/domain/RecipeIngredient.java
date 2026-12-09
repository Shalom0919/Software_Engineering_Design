package cn.freshchef.recipe.domain;

import java.math.BigDecimal;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Unit;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 recipe_ingredient（详细设计第 3 章 RecipeIngredient）。 */
@Getter
@Setter
@TableName(value = "recipe_ingredient")
public class RecipeIngredient extends BaseEntity {

    /** 字典匹配允许为空（与 id、recipeId、dictId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 字典匹配允许为空（与 id、recipeId、dictId 共用说明） */
    private Long recipeId;

    /** 字典匹配允许为空（与 id、recipeId、dictId 共用说明） */
    private Long dictId;

    /** quantity 可空代表适量（与 name、quantity、unit 共用说明） */
    private String name;

    /** quantity 可空代表适量（与 name、quantity、unit 共用说明） */
    private BigDecimal quantity;

    /** quantity 可空代表适量（与 name、quantity、unit 共用说明） */
    private Unit unit;

    /** 区分主料与调料，支持缺主料筛选 */
    private Boolean mainIngredient;
}
