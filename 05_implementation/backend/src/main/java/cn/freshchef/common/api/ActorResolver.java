package cn.freshchef.common.api;

/**
 * 令牌 → Actor 的解析端口（由 auth 实现）：只查 Redis 会话，不逐次读 MySQL（详细设计 6.1）。
 */
public interface ActorResolver {

    /** 按令牌查 Redis 会话构造 Actor，查不到返回 20001；角色和资源约束仍在业务服务检查。 */
    Actor requireActor(String bearerToken);
}
