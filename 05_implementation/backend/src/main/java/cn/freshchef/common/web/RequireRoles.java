package cn.freshchef.common.web;

import cn.freshchef.common.domain.Role;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 声明接口允许的角色；方法上的注解优先于类上的。未标注且未标 {@link PermitAnonymous} 时按仅 USER 处理。 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequireRoles {

    Role[] value();
}
