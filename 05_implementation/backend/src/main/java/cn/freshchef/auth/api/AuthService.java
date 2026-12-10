package cn.freshchef.auth.api;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.Role;

/**
 * auth 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface AuthService {

    /** 按客户端类型限制角色；锁定账号检查、BCrypt 校验、错误计数与审计后签发会话。 */
    SessionView login(LoginCommand cmd);

    /** 通过 WechatGateway 换取 OpenID，创建或加载普通用户；首次建号在同一事务调用 profile 初始化偏好。 */
    SessionView loginWechat(String code);

    /** 校验账号唯一与密码规则，事务内建普通账号和偏好，禁止注册管理员。 */
    Long register(RegisterCommand cmd);

    /** 校验归属冲突；成功后写审计并发布可信收件人更新事件；冲突返回 409，不合并账号。 */
    void bindWechat(Actor actor, String code);

    /** 重新验证当前会话与凭据，微信无密码账号可首次补设账密。 */
    void setCredentials(Actor actor, CredentialsCommand cmd);

    /** 供 sysadmin 调用；禁止自封禁，更新状态、写审计，提交后删除该用户全部 Redis 令牌。 */
    void changeAccountState(Actor admin, AccountStateCommand cmd);

    /** 删除当前会话映射与用户令牌索引；幂等返回。 */
    void logout(String token);

    /** 返回登录名、是否设密码与是否绑定微信，不含哈希与 OpenID（API-AUTH-05）。 */
    SecurityView security(Actor actor);

    /** 未设密码时拒绝（20007）；清空 open_id 并通知 notify 清零订阅次数，写审计（API-AUTH-08）。 */
    void unbindWechat(Actor actor);

    /** 供 sysadmin 只读分页查询账号凭证与风控字段，不含哈希与 OpenID（API-SYS-01）；条件为空表示不限。 */
    Page<AccountSummary> listAccounts(String keyword, Role role, AccountStatus status, PageQuery page);
}
