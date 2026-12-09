package cn.freshchef.common.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.common.domain.AuditLog;
import org.apache.ibatis.annotations.Mapper;

/** audit_log 的数据访问；只有 common 模块可以使用（唯一写入模块）。 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
