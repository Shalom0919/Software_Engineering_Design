package cn.freshchef.profile.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.profile.domain.UserProfile;
import org.apache.ibatis.annotations.Mapper;

/** user_profile 的数据访问；只有 profile 模块可以使用（唯一写入模块）。 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {
}
