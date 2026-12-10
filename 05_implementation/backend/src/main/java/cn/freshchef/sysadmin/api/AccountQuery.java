package cn.freshchef.sysadmin.api;

import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.Role;
import lombok.Getter;
import lombok.Setter;

/** 账号列表查询条件（API-SYS-01）；keyword 按登录名模糊匹配。 */
@Getter
@Setter
public class AccountQuery extends PageQuery {

    private String keyword;

    private Role role;

    private AccountStatus accountStatus;
}
