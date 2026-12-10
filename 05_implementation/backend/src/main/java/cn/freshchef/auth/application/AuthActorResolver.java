package cn.freshchef.auth.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ActorResolver;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.NotImplementedYetException;
import org.springframework.stereotype.Service;

/** ActorResolver 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class AuthActorResolver implements ActorResolver {

    @Override
    public Actor requireActor(String bearerToken) {
        // TODO（auth 负责人）：按令牌查 Redis 会话构造 Actor，查不到返回 20001（详细设计 6.1）。
        // 骨架阶段一律视为未登录。
        throw new BizException(ErrorCode.SESSION_EXPIRED);
    }
}
