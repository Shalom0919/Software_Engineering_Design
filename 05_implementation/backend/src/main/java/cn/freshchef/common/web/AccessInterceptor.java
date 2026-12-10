package cn.freshchef.common.web;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 接口访问控制：{@link PermitAnonymous} 直接放行；否则要求已登录且角色在 {@link RequireRoles} 允许范围内。
 *
 * <p>入口校验由注解完成：管理端控制器都标了管理员角色，其余接口默认只接受 USER，角色不符返回 22001；
 * 20009 只用于两个登录接口的入口与角色不符（概要设计 7.1），这里不按路径前缀另判。
 */
@Component
public class AccessInterceptor implements HandlerInterceptor {

    private static final Role[] DEFAULT_ROLES = {Role.USER};

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        if (AnnotatedElementUtils.hasAnnotation(method.getMethod(), PermitAnonymous.class)
                || AnnotatedElementUtils.hasAnnotation(method.getBeanType(), PermitAnonymous.class)) {
            return true;
        }
        Actor actor = ActorContext.require();
        Role[] roles = DEFAULT_ROLES;
        RequireRoles onMethod = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), RequireRoles.class);
        RequireRoles onType = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequireRoles.class);
        if (onMethod != null) {
            roles = onMethod.value();
        } else if (onType != null) {
            roles = onType.value();
        }
        if (Arrays.stream(roles).noneMatch(r -> r == actor.role())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return true;
    }
}
