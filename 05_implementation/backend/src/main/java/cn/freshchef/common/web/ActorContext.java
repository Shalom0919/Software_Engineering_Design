package cn.freshchef.common.web;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;

/** 当前线程的 Actor。由 {@link AuthFilter} 写入并在请求结束时清除；控制器通过 {@link #require()} 取得。 */
public final class ActorContext {

    private static final ThreadLocal<Actor> HOLDER = new ThreadLocal<>();

    private ActorContext() {
    }

    static void set(Actor actor) {
        HOLDER.set(actor);
    }

    static void clear() {
        HOLDER.remove();
    }

    /** 可能为空（匿名请求）。 */
    public static Actor get() {
        return HOLDER.get();
    }

    /** 需要登录的接口使用；未登录抛 20001。 */
    public static Actor require() {
        Actor actor = HOLDER.get();
        if (actor == null) {
            throw new BizException(ErrorCode.SESSION_EXPIRED);
        }
        return actor;
    }
}
