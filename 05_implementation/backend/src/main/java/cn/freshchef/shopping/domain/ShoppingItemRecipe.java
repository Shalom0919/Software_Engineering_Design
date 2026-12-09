package cn.freshchef.shopping.domain;

import java.math.BigDecimal;
import cn.freshchef.common.domain.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 shopping_item_recipe（详细设计第 3 章 ShoppingItemRecipe）。 */
@Getter
@Setter
@TableName(value = "shopping_item_recipe")
public class ShoppingItemRecipe extends BaseEntity {

    /** 清单与菜谱贡献关系（与 id、userId、shoppingItemId、recipeId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 清单与菜谱贡献关系（与 id、userId、shoppingItemId、recipeId 共用说明） */
    private Long userId;

    /** 清单与菜谱贡献关系（与 id、userId、shoppingItemId、recipeId 共用说明） */
    private Long shoppingItemId;

    /** 清单与菜谱贡献关系（与 id、userId、shoppingItemId、recipeId 共用说明） */
    private Long recipeId;

    /** 同基本单位下的贡献量；删除菜谱时回减 */
    private BigDecimal contributionQuantity;
}
