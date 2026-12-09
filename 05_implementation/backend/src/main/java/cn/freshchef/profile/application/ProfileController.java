package cn.freshchef.profile.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.profile.api.ProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ProfileController：承接 API-PROF-01～03（偏好与居家人数）。
 * 只做身份提取、参数校验与响应包装，业务在 ProfileService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class ProfileController {

    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    /**
     * API-PROF-01 查询个人偏好（用户 · I1 · UC-02）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @GetMapping("/api/v1/profile")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> getProfile() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PROF-01 查询个人偏好");
    }

    /**
     * API-PROF-02 修改个人偏好（用户 · I1 · UC-02）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PutMapping("/api/v1/profile")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> updateProfile() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PROF-02 修改个人偏好");
    }

    /**
     * API-PROF-03 修改居家人数（用户 · I1 · UC-02）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PatchMapping("/api/v1/profile/household-size")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> changeHouseholdSize() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PROF-03 修改居家人数");
    }
}
