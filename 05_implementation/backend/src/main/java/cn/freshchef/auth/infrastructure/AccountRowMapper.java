package cn.freshchef.auth.infrastructure;

import cn.freshchef.auth.domain.AccountRow;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** user_account 的数据访问；只有 auth 模块可以使用（唯一写入模块）。 */
@Mapper
public interface AccountRowMapper extends BaseMapper<AccountRow> {

    /** 按登录名读取账号；不存在返回 null。 */
    default AccountRow selectByUsername(String username) {
        return selectOne(new LambdaQueryWrapper<AccountRow>().eq(AccountRow::getUsername, username));
    }

    /** 按 OpenID 读取账号；不存在返回 null。 */
    default AccountRow selectByOpenId(String openId) {
        return selectOne(new LambdaQueryWrapper<AccountRow>().eq(AccountRow::getOpenId, openId));
    }
}
