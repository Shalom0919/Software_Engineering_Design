package cn.freshchef.common.api;

/**
 * 令牌 → Actor 的解析端口（由 auth 实现）：校验会话与账号状态/版本。
 */
public interface ActorResolver {

    /** 解析会话并校验当前账号状态/版本；角色和资源约束仍在业务服务检查。 */
    Actor requireActor(String bearerToken);
}
