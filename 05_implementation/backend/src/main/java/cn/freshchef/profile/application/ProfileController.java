package cn.freshchef.profile.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.profile.api.ProfileCommand;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.profile.api.ProfileView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    /** API-PROF-03 的请求体。 */
    public record HouseholdRequest(@NotNull @Min(1) @Max(10) Integer householdSize) {
    }

    /** API-PROF-01 查询个人偏好（用户 · I1 · UC-02）。 */
    @GetMapping("/api/v1/profile")
    @RequireRoles({Role.USER})
    public ApiResponse<ProfileView> getProfile() {
        return ApiResponse.ok(service.getOwned(ActorContext.require().userId()));
    }

    /** API-PROF-02 修改个人偏好（用户 · I1 · UC-02）。 */
    @PutMapping("/api/v1/profile")
    @RequireRoles({Role.USER})
    public ApiResponse<ProfileView> updateProfile(@Valid @RequestBody ProfileCommand cmd) {
        return ApiResponse.ok(service.update(ActorContext.require(), cmd));
    }

    /** API-PROF-03 修改居家人数（用户 · I1 · UC-02）。 */
    @PatchMapping("/api/v1/profile/household-size")
    @RequireRoles({Role.USER})
    public ApiResponse<Map<String, Integer>> changeHouseholdSize(@Valid @RequestBody HouseholdRequest req) {
        return ApiResponse.ok(Map.of("householdSize", service.changeHousehold(ActorContext.require(), req.householdSize())));
    }
}
