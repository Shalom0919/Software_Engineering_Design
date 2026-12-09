package cn.freshchef.notify.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.notify.domain.Notification;
import org.apache.ibatis.annotations.Mapper;

/** notification 的数据访问；只有 notify 模块可以使用（唯一写入模块）。 */
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
}
