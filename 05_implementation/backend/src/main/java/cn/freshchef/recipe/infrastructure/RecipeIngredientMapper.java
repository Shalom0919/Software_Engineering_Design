package cn.freshchef.recipe.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.recipe.domain.RecipeIngredient;
import org.apache.ibatis.annotations.Mapper;

/** recipe_ingredient 的数据访问；只有 recipe 模块可以使用（唯一写入模块）。 */
@Mapper
public interface RecipeIngredientMapper extends BaseMapper<RecipeIngredient> {
}
