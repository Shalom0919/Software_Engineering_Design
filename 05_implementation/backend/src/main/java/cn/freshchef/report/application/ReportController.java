package cn.freshchef.report.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.report.api.AdviceCommand;
import cn.freshchef.report.api.CategoryDetail;
import cn.freshchef.report.api.MonthView;
import cn.freshchef.report.api.ReportService;
import cn.freshchef.report.api.ReportView;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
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

    /** API-RPT-01 查询月报（用户 · I1 · UC-10）：当月经 ledger/inventory 实时计算，往月优先读归档。 */
    @GetMapping("/api/v1/report/monthly")
    @RequireRoles({Role.USER})
    public ApiResponse<ReportView> monthly(@RequestParam String month) {
        return ApiResponse.ok(service.query(ActorContext.require(), parseMonth(month)));
    }

    /** API-RPT-02 月报月份列表（用户 · I1 · UC-10）。 */
    @GetMapping("/api/v1/report/months")
    @RequireRoles({Role.USER})
    public ApiResponse<List<MonthView>> months() {
        return ApiResponse.ok(service.months(ActorContext.require()));
    }

    /** API-RPT-03 品类下钻（用户 · I1 · UC-10）。 */
    @GetMapping("/api/v1/report/monthly/{month}/categories/{category}")
    @RequireRoles({Role.USER})
    public ApiResponse<CategoryDetail> category(@PathVariable String month, @PathVariable String category) {
        return ApiResponse.ok(service.category(ActorContext.require(), parseMonth(month), parseCategory(category)));
    }

    /** API-RPT-04 处理减量建议（用户 · I1 · UC-10、UC-08）。 */
    @PutMapping("/api/v1/report/advices/{adviceId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Map<String, Object>> handleAdvice(@PathVariable Long adviceId,
                                                         @Valid @RequestBody AdviceCommand body) {
        body.setAdviceId(adviceId);
        service.changeAdvice(ActorContext.require(), body);
        return ApiResponse.ok(Map.of("adviceId", adviceId, "status", body.getStatus()));
    }

    private static YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "月份格式应为 YYYY-MM");
        }
    }

    private static Category parseCategory(String category) {
        try {
            return Category.valueOf(category);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的食材品类");
        }
    }
}
