package cn.freshchef.notify.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.notify.domain.PushLog;
import org.apache.ibatis.annotations.Mapper;

/** push_log 的数据访问；只有 notify 模块可以使用（唯一写入模块）。 */
@Mapper
public interface PushLogMapper extends BaseMapper<PushLog> {
}
