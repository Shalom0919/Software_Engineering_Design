package cn.freshchef.sysadmin.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.sysadmin.domain.SystemConfig;
import org.apache.ibatis.annotations.Mapper;

/** system_config 的数据访问；只有 sysadmin 模块可以使用（唯一写入模块）。 */
@Mapper
public interface SystemConfigMapper extends BaseMapper<SystemConfig> {
}
