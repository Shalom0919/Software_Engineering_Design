package cn.freshchef.auth.api;

import cn.freshchef.common.domain.Role;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

/**
 * 登录结果（API-AUTH-01、02、03、09）。各入口只填自己字段表里的字段，未填的不输出。
 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SessionView {

    private String token;
    private Long userId;
    private Role role;
    private String username;
    private String nickname;
    private Boolean passwordSet;
    private Boolean wechatBound;
    private Boolean newAccount;
    private Boolean needSetPassword;
}
