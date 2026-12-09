package cn.freshchef.preentry.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.preentry.api.PreEntryService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    /**
     * API-PRE-01 创建外部预录入批次（用户 · I1 · UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PostMapping("/api/v1/preentry/batches")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> createBatch() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-01 创建外部预录入批次");
    }

    /**
     * API-PRE-02 小票识别建批（用户 · I2 · UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PostMapping("/api/v1/preentry/receipts")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> recognizeReceipt() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-02 小票识别建批");
    }

    /**
     * API-PRE-03 批次详情（用户 · I1 · UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/preentry/batches/{batchId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> getBatch(@PathVariable Long batchId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-03 批次详情");
    }

    /**
     * API-PRE-04 确认批次并双轨记账（用户 · I1 · UC-05、UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PostMapping("/api/v1/preentry/batches/{batchId}/confirm")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> confirmBatch(@PathVariable Long batchId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-04 确认批次并双轨记账");
    }

    /**
     * API-PRE-05 修改预录入条目（用户 · I1 · UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PutMapping("/api/v1/preentry/batches/{batchId}/items/{preId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> reviseItem(@PathVariable Long batchId, @PathVariable Long preId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-05 修改预录入条目");
    }

    /**
     * API-PRE-06 删除预录入条目（用户 · I1 · UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @DeleteMapping("/api/v1/preentry/batches/{batchId}/items/{preId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> deleteItem(@PathVariable Long batchId, @PathVariable Long preId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-06 删除预录入条目");
    }

    /**
     * API-PRE-07 预录入批次列表（用户 · I1 · UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/preentry/batches")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listBatches() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-07 预录入批次列表");
    }

    /**
     * API-PRE-08 可同步账单列表（用户 · I1 · UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/preentry/bills")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listBills() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-08 可同步账单列表");
    }

    /**
     * API-PRE-09 已确认日用品明细（用户 · I1 · UC-05、UC-10）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/preentry/non-food-items")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listNonFoodItems() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-PRE-09 已确认日用品明细");
    }
}
