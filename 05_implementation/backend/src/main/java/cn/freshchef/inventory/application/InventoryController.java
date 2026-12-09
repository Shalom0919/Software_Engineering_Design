package cn.freshchef.inventory.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.inventory.api.InventoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * InventoryController：承接 API-INV-01～09（库存、核销与撤销）。
 * 只做身份提取、参数校验与响应包装，业务在 InventoryService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    /**
     * API-INV-01 库存列表（用户 · I1 · UC-04、UC-06）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/inventory/foods")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listFoods() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-01 库存列表");
    }

    /**
     * API-INV-02 库存概览（用户 · I1 · UC-04）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/inventory/overview")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> overview() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-02 库存概览");
    }

    /**
     * API-INV-03 入库预估（用户 · I1 · UC-04）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @GetMapping("/api/v1/inventory/foods/estimate")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> estimate() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-03 入库预估");
    }

    /**
     * API-INV-04 手动入库（用户 · I1 · UC-04）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PostMapping("/api/v1/inventory/foods")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> addFood() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-04 手动入库");
    }

    /**
     * API-INV-05 修改食材信息（用户 · I1 · UC-04）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PutMapping("/api/v1/inventory/foods/{foodId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> updateFood(@PathVariable Long foodId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-05 修改食材信息");
    }

    /**
     * API-INV-06 消耗扣减（用户 · I1 · UC-04）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PostMapping("/api/v1/inventory/foods/{foodId}/consume")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> consume(@PathVariable Long foodId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-06 消耗扣减");
    }

    /**
     * API-INV-07 过期丢弃（用户 · I1 · UC-04、UC-10）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PostMapping("/api/v1/inventory/foods/{foodId}/discard")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> discard(@PathVariable Long foodId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-07 过期丢弃");
    }

    /**
     * API-INV-08 更新调料余量（用户 · I1 · UC-04）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PutMapping("/api/v1/inventory/foods/{foodId}/remaining-level")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> updateRemainingLevel(@PathVariable Long foodId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-08 更新调料余量");
    }

    /**
     * API-INV-09 撤销最近一次核销（用户 · I1 · UC-04）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.4 节对应接口。
     */
    @PostMapping("/api/v1/inventory/logs/{logId}/revoke")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> revokeLog(@PathVariable Long logId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-INV-09 撤销最近一次核销");
    }
}
