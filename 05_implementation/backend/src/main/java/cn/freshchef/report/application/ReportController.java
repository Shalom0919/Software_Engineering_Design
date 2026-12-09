package cn.freshchef.report.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.report.api.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ReportController：承接 API-RPT-01～04（月报与减量建议）。
 * 只做身份提取、参数校验与响应包装，业务在 ReportService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    /**
     * API-RPT-01 查询月报（用户 · I1 · UC-10）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/report/monthly")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> monthly() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RPT-01 查询月报");
    }

    /**
     * API-RPT-02 月报月份列表（用户 · I1 · UC-10）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/report/months")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> months() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RPT-02 月报月份列表");
    }

    /**
     * API-RPT-03 品类下钻（用户 · I1 · UC-10）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/report/monthly/{month}/categories/{category}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> category(@PathVariable String month, @PathVariable String category) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RPT-03 品类下钻");
    }

    /**
     * API-RPT-04 处理减量建议（用户 · I1 · UC-10、UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @PutMapping("/api/v1/report/advices/{adviceId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> handleAdvice(@PathVariable Long adviceId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RPT-04 处理减量建议");
    }
}
