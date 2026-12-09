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
        // TODO（auth 负责人）：校验 Redis 会话与 MySQL 账号状态/sessionVersion 后构造 Actor（详细设计 6.1）。
        // 骨架阶段一律视为未登录。
        throw new BizException(ErrorCode.SESSION_EXPIRED);
    }
}
