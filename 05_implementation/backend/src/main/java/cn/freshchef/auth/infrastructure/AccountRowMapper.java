package cn.freshchef.auth.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.auth.domain.AccountRow;
import org.apache.ibatis.annotations.Mapper;

/** user_account 的数据访问；只有 auth 模块可以使用（唯一写入模块）。 */
@Mapper
public interface AccountRowMapper extends BaseMapper<AccountRow> {
}
