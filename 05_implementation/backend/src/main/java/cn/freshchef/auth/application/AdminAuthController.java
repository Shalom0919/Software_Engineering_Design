package cn.freshchef.auth.application;

import cn.freshchef.auth.api.AuthService;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.web.PermitAnonymous;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AdminAuthController：承接 API-AUTH-09（只签发管理员会话）。
 * 只做身份提取、参数校验与响应包装，业务在 AuthService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class AdminAuthController {

    private final AuthService service;

    public AdminAuthController(AuthService service) {
        this.service = service;
    }

    /**
     * API-AUTH-09 管理员登录（游客（工作台） · I1 · UC-03、UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/admin/auth/login")
    @PermitAnonymous
    public ApiResponse<Object> adminLogin() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AUTH-09 管理员登录");
    }
}
