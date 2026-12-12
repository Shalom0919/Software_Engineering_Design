package cn.freshchef.preentry.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.PreEntrySource;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.integration.api.BillQuery;
import cn.freshchef.preentry.api.BatchQuery;
import cn.freshchef.preentry.api.BatchSummary;
import cn.freshchef.preentry.api.BatchView;
import cn.freshchef.preentry.api.BillSummary;
import cn.freshchef.preentry.api.ConfirmBatchCommand;
import cn.freshchef.preentry.api.ConfirmationView;
import cn.freshchef.preentry.api.ImportCommand;
import cn.freshchef.preentry.api.NonFoodItemView;
import cn.freshchef.preentry.api.PreEntryService;
import cn.freshchef.preentry.api.ReviseItemCommand;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * PreEntryController：承接 API-PRE-01～09（预录入与双轨确认）。
 * 只做身份提取、参数校验与响应包装，业务在 PreEntryService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class PreEntryController {

    private final PreEntryService service;

    public PreEntryController(PreEntryService service) {
        this.service = service;
    }

    /** API-PRE-01 创建外部预录入批次（用户 · I1 · UC-05）。 */
    @PostMapping("/api/v1/preentry/batches")
    @RequireRoles({Role.USER})
    public ApiResponse<BatchView> createBatch(@Valid @RequestBody ImportCommand cmd) {
        return ApiResponse.ok(service.importBill(ActorContext.require(), cmd));
    }

    /** API-PRE-02 小票识别建批（用户 · I2 · UC-05）：本阶段不实现，保持 501。 */
    @PostMapping("/api/v1/preentry/receipts")
    @RequireRoles({Role.USER})
    public ApiResponse<BatchView> recognizeReceipt() {
        throw new NotImplementedYetException("API-PRE-02 小票识别建批");
    }

    /** API-PRE-03 批次详情（用户 · I1 · UC-05）。 */
    @GetMapping("/api/v1/preentry/batches/{batchId}")
    @RequireRoles({Role.USER})
    public ApiResponse<BatchView> getBatch(@PathVariable Long batchId) {
        return ApiResponse.ok(service.getBatch(ActorContext.require(), batchId));
    }

    /** API-PRE-04 确认批次并双轨记账（用户 · I1 · UC-05、UC-08）。 */
    @PostMapping("/api/v1/preentry/batches/{batchId}/confirm")
    @RequireRoles({Role.USER})
    public ApiResponse<ConfirmationView> confirmBatch(@PathVariable Long batchId,
                                                      @RequestBody(required = false) ConfirmBatchCommand body) {
        ConfirmBatchCommand cmd = body == null ? new ConfirmBatchCommand() : body;
        cmd.setBatchId(batchId);
        return ApiResponse.ok(service.confirm(ActorContext.require(), cmd));
    }

    /** API-PRE-05 修改预录入条目（用户 · I1 · UC-05）。 */
    @PutMapping("/api/v1/preentry/batches/{batchId}/items/{preId}")
    @RequireRoles({Role.USER})
    public ApiResponse<BatchView> reviseItem(@PathVariable Long batchId, @PathVariable Long preId,
                                             @Valid @RequestBody ReviseItemCommand body) {
        body.setBatchId(batchId);
        body.setPreId(preId);
        return ApiResponse.ok(service.reviseItem(ActorContext.require(), body));
    }

    /** API-PRE-06 删除预录入条目（用户 · I1 · UC-05）。 */
    @DeleteMapping("/api/v1/preentry/batches/{batchId}/items/{preId}")
    @RequireRoles({Role.USER})
    public ApiResponse<BatchView> deleteItem(@PathVariable Long batchId, @PathVariable Long preId) {
        return ApiResponse.ok(service.deleteItem(ActorContext.require(), batchId, preId));
    }

    /** API-PRE-07 预录入批次列表（用户 · I1 · UC-05）。 */
    @GetMapping("/api/v1/preentry/batches")
    @RequireRoles({Role.USER})
    public ApiResponse<Page<BatchSummary>> listBatches(@Valid @ModelAttribute BatchQuery query) {
        return ApiResponse.ok(service.listBatches(ActorContext.require(), query));
    }

    /** API-PRE-08 可同步账单列表（用户 · I1 · UC-05）。 */
    @GetMapping("/api/v1/preentry/bills")
    @RequireRoles({Role.USER})
    public ApiResponse<List<BillSummary>> listBills(@RequestParam PreEntrySource source,
                                                    @RequestParam(required = false) Integer days) {
        BillQuery query = new BillQuery();
        query.setSource(source);
        query.setDays(days);
        return ApiResponse.ok(service.listBills(ActorContext.require(), query));
    }

    /** API-PRE-09 已确认日用品明细（用户 · I1 · UC-05、UC-10）。 */
    @GetMapping("/api/v1/preentry/non-food-items")
    @RequireRoles({Role.USER})
    public ApiResponse<Page<NonFoodItemView>> listNonFoodItems(@RequestParam String month,
                                                               @Valid @ModelAttribute PageQuery page) {
        return ApiResponse.ok(service.listNonFood(ActorContext.require(), parseMonth(month), page));
    }

    private static YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "月份格式应为 YYYY-MM");
        }
    }
}
