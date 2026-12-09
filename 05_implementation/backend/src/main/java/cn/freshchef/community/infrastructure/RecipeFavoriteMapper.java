package cn.freshchef.community.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.community.domain.RecipeFavorite;
import org.apache.ibatis.annotations.Mapper;

/** recipe_favorite 的数据访问；只有 community 模块可以使用（唯一写入模块）。 */
@Mapper
public interface RecipeFavoriteMapper extends BaseMapper<RecipeFavorite> {
}
