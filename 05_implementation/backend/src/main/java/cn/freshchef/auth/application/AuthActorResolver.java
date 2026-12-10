package cn.freshchef.auth.application;

import cn.freshchef.auth.infrastructure.SessionStore;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ActorResolver;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

/** 只按令牌查 Redis 会话构造 Actor，不逐次读 MySQL；查不到返回 20001（详细设计 6.1）。 */
@Service
public class AuthActorResolver implements ActorResolver {

    private final SessionStore sessions;

    public AuthActorResolver(SessionStore sessions) {
        this.sessions = sessions;
    }

    @Override
    public Actor requireActor(String bearerToken) {
        SessionStore.Session session = sessions.find(bearerToken);
        if (session == null) {
            throw new BizException(ErrorCode.SESSION_EXPIRED);
        }
        return new Actor(session.userId(), session.role(), MDC.get(ApiResponse.TRACE_KEY));
    }
}
