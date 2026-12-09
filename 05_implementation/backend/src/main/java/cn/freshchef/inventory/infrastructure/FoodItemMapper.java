package cn.freshchef.inventory.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.inventory.domain.FoodItem;
import org.apache.ibatis.annotations.Mapper;

/** food_item 的数据访问；只有 inventory 模块可以使用（唯一写入模块）。 */
@Mapper
public interface FoodItemMapper extends BaseMapper<FoodItem> {
}
