package cn.freshchef.recipe.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.recipe.domain.Recipe;
import org.apache.ibatis.annotations.Mapper;

/** recipe 的数据访问；只有 recipe 模块可以使用（唯一写入模块）。 */
@Mapper
public interface RecipeMapper extends BaseMapper<Recipe> {
}
