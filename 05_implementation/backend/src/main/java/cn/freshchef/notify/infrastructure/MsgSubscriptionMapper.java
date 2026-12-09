package cn.freshchef.notify.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.notify.domain.MsgSubscription;
import org.apache.ibatis.annotations.Mapper;

/** msg_subscription 的数据访问；只有 notify 模块可以使用（唯一写入模块）。 */
@Mapper
public interface MsgSubscriptionMapper extends BaseMapper<MsgSubscription> {
}
