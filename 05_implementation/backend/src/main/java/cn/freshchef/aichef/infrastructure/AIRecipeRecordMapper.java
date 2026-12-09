package cn.freshchef.aichef.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.aichef.domain.AIRecipeRecord;
import org.apache.ibatis.annotations.Mapper;

/** ai_recipe_record 的数据访问；只有 aichef 模块可以使用（唯一写入模块）。 */
@Mapper
public interface AIRecipeRecordMapper extends BaseMapper<AIRecipeRecord> {
}
