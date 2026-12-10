package cn.freshchef.expiry.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.expiry.api.ExpiryService;
import cn.freshchef.expiry.api.ExpirySummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ExpiryController：承接 API-EXP-01（只读汇总）。
 * 只做身份提取、参数校验与响应包装，业务在 ExpiryService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class ExpiryController {

    private final ExpiryService service;

    public ExpiryController(ExpiryService service) {
        this.service = service;
    }

    /** API-EXP-01 临期预警汇总（用户 · I1 · UC-06）。 */
    @GetMapping("/api/v1/expiry/summary")
    @RequireRoles({Role.USER})
    public ApiResponse<ExpirySummary> summary() {
        return ApiResponse.ok(service.summarize(ActorContext.require()));
    }
}
