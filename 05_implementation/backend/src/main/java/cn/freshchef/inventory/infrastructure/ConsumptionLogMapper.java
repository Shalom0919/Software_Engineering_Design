package cn.freshchef.inventory.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.inventory.domain.ConsumptionLog;
import org.apache.ibatis.annotations.Mapper;

/** consumption_log 的数据访问；只有 inventory 模块可以使用（唯一写入模块）。 */
@Mapper
public interface ConsumptionLogMapper extends BaseMapper<ConsumptionLog> {
}
