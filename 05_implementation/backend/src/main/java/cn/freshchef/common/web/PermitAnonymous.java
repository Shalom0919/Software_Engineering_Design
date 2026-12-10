package cn.freshchef.common.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记允许匿名访问的接口。白名单只有 API-AUTH-01、02、03、09 与 API-RCP-01～04（U29）；
 * 带了无效令牌的请求即使访问匿名接口也返回 401，不会静默降为游客。
 * API-AUTH-04 退出登录也标了本注解，但它自己检查请求头里的令牌（见 AuthController.logout）。
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface PermitAnonymous {
}
