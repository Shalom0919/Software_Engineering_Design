package cn.freshchef.shopping.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.shopping.domain.ShoppingItemRecipe;
import org.apache.ibatis.annotations.Mapper;

/** shopping_item_recipe 的数据访问；只有 shopping 模块可以使用（唯一写入模块）。 */
@Mapper
public interface ShoppingItemRecipeMapper extends BaseMapper<ShoppingItemRecipe> {
}
