package cn.freshchef.expiry.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.expiry.api.ExpiryService;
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

    /**
     * API-EXP-01 临期预警汇总（用户 · I1 · UC-06）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/expiry/summary")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> summary() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-EXP-01 临期预警汇总");
    }
}
