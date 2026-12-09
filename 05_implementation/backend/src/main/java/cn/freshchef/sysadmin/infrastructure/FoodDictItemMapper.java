package cn.freshchef.sysadmin.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.sysadmin.domain.FoodDictItem;
import org.apache.ibatis.annotations.Mapper;

/** food_dict_item 的数据访问；只有 sysadmin 模块可以使用（唯一写入模块）。 */
@Mapper
public interface FoodDictItemMapper extends BaseMapper<FoodDictItem> {
}
