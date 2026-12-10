package cn.freshchef.auth.application;

import cn.freshchef.auth.api.AuthService;
import cn.freshchef.auth.api.CredentialsCommand;
import cn.freshchef.auth.api.LoginCommand;
import cn.freshchef.auth.api.RegisterCommand;
import cn.freshchef.auth.api.SecurityView;
import cn.freshchef.auth.api.SessionView;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.AuthFilter;
import cn.freshchef.common.web.PermitAnonymous;
import cn.freshchef.common.web.RequireRoles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * AuthController：承接 API-AUTH-01～08（登录、注册、退出、账号安全）。
 * 只做身份提取、参数校验与响应包装，业务在 AuthService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    /** API-AUTH-02、07 的请求体。 */
    public record JsCodeRequest(@NotBlank String jsCode) {
    }

    /** API-AUTH-01 账密登录（游客 · I1 · UC-01）。 */
    @PostMapping("/api/v1/auth/login")
    @PermitAnonymous
    public ApiResponse<SessionView> login(@Valid @RequestBody LoginCommand cmd) {
        return ApiResponse.ok(service.login(cmd));
    }

    /** API-AUTH-02 微信登录（游客 · I1 · UC-01）。 */
    @PostMapping("/api/v1/auth/wechat-login")
    @PermitAnonymous
    public ApiResponse<SessionView> wechatLogin(@Valid @RequestBody JsCodeRequest req) {
        return ApiResponse.ok(service.loginWechat(req.jsCode()));
    }

    /** API-AUTH-03 注册账号（游客 · I1 · UC-01）：注册成功后直接登录。 */
    @PostMapping("/api/v1/auth/register")
    @PermitAnonymous
    public ApiResponse<SessionView> register(@Valid @RequestBody RegisterCommand cmd) {
        service.register(cmd);
        LoginCommand login = new LoginCommand();
        login.setUsername(cmd.getUsername());
        login.setPassword(cmd.getPassword());
        SessionView session = service.login(login);
        SessionView view = new SessionView();
        view.setToken(session.getToken());
        view.setUserId(session.getUserId());
        view.setNickname(session.getNickname());
        return ApiResponse.ok(view);
    }

    /**
     * API-AUTH-04 退出登录（用户/管理员 · I1 · UC-01）：令牌已失效时仍返回成功（概要设计 3.1.3）。
     * 因此不经 Actor 校验：{@link AuthFilter} 对本路径不解析令牌，这里直接按请求头删除会话；没带令牌返回 20001。
     */
    @PostMapping(AuthFilter.LOGOUT_PATH)
    @PermitAnonymous
    public ApiResponse<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BizException(ErrorCode.SESSION_EXPIRED);
        }
        service.logout(authorization.substring("Bearer ".length()).trim());
        return ApiResponse.ok();
    }

    /** API-AUTH-05 查询账号安全状态（用户 · I1 · UC-01）。 */
    @GetMapping("/api/v1/auth/security")
    @RequireRoles({Role.USER})
    public ApiResponse<SecurityView> security() {
        return ApiResponse.ok(service.security(ActorContext.require()));
    }

    /** API-AUTH-06 补设或修改账密（用户 · I1 · UC-01）：成功后该账号全部令牌失效。 */
    @PutMapping("/api/v1/auth/credentials")
    @RequireRoles({Role.USER})
    public ApiResponse<Map<String, Object>> setCredentials(@Valid @RequestBody CredentialsCommand cmd) {
        Actor actor = ActorContext.require();
        service.setCredentials(actor, cmd);
        return ApiResponse.ok(Map.of("username", service.security(actor).username(), "passwordSet", true));
    }

    /** API-AUTH-07 绑定微信（用户 · I1 · UC-01）。 */
    @PostMapping("/api/v1/auth/wechat-binding")
    @RequireRoles({Role.USER})
    public ApiResponse<Map<String, Object>> bindWechat(@Valid @RequestBody JsCodeRequest req) {
        service.bindWechat(ActorContext.require(), req.jsCode());
        return ApiResponse.ok(Map.of("wechatBound", true));
    }

    /** API-AUTH-08 解绑微信（用户 · I1 · UC-01）。 */
    @DeleteMapping("/api/v1/auth/wechat-binding")
    @RequireRoles({Role.USER})
    public ApiResponse<Map<String, Object>> unbindWechat() {
        service.unbindWechat(ActorContext.require());
        return ApiResponse.ok(Map.of("wechatBound", false));
    }
}
