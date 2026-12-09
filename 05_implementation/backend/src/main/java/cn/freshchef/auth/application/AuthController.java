package cn.freshchef.auth.application;

import cn.freshchef.auth.api.AuthService;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.PermitAnonymous;
import cn.freshchef.common.web.RequireRoles;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    /**
     * API-AUTH-01 账密登录（游客 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/auth/login")
    @PermitAnonymous
    public ApiResponse<Object> login() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-01 账密登录");
    }

    /**
     * API-AUTH-02 微信登录（游客 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/auth/wechat-login")
    @PermitAnonymous
    public ApiResponse<Object> wechatLogin() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-02 微信登录");
    }

    /**
     * API-AUTH-03 注册账号（游客 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/auth/register")
    @PermitAnonymous
    public ApiResponse<Object> register() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-03 注册账号");
    }

    /**
     * API-AUTH-04 退出登录（用户/管理员 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/auth/logout")
    @RequireRoles({Role.USER, Role.CONTENT_ADMIN, Role.SYSTEM_ADMIN})
    public ApiResponse<Object> logout() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-04 退出登录");
    }

    /**
     * API-AUTH-05 查询账号安全状态（用户 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @GetMapping("/api/v1/auth/security")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> security() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-05 查询账号安全状态");
    }

    /**
     * API-AUTH-06 补设或修改账密（用户 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PutMapping("/api/v1/auth/credentials")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> setCredentials() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-06 补设或修改账密");
    }

    /**
     * API-AUTH-07 绑定微信（用户 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/auth/wechat-binding")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> bindWechat() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-07 绑定微信");
    }

    /**
     * API-AUTH-08 解绑微信（用户 · I1 · UC-01）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @DeleteMapping("/api/v1/auth/wechat-binding")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> unbindWechat() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-08 解绑微信");
    }
}
