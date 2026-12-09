package cn.freshchef.shopping.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.shopping.api.ShoppingService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ShoppingController：承接 API-SHOP-01～09（清单与离线同步）。
 * 只做身份提取、参数校验与响应包装，业务在 ShoppingService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class ShoppingController {

    private final ShoppingService service;

    public ShoppingController(ShoppingService service) {
        this.service = service;
    }

    /**
     * API-SHOP-01 查询采购清单（用户 · I1 · UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/shopping/items")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listItems() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-01 查询采购清单");
    }

    /**
     * API-SHOP-02 手动添加清单项（用户 · I1 · UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/shopping/items")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> addManual() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-02 手动添加清单项");
    }

    /**
     * API-SHOP-03 按菜谱加入清单（用户 · I1 · UC-07、UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/shopping/items/from-recipes")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> addFromRecipes() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-03 按菜谱加入清单");
    }

    /**
     * API-SHOP-04 从 AI 方案导入缺料（用户 · I2 · UC-08、UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/shopping/items/from-ai")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> addFromAi() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-04 从 AI 方案导入缺料");
    }

    /**
     * API-SHOP-05 修改清单项（用户 · I1 · UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PutMapping("/api/v1/shopping/items/{itemId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> updateItem(@PathVariable Long itemId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-05 修改清单项");
    }

    /**
     * API-SHOP-06 一键转入冰箱（用户 · I1 · UC-08、UC-05）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/shopping/transfer")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> transfer() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-06 一键转入冰箱");
    }

    /**
     * API-SHOP-07 删除清单项（用户 · I1 · UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @DeleteMapping("/api/v1/shopping/items/{itemId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> deleteItem(@PathVariable Long itemId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-07 删除清单项");
    }

    /**
     * API-SHOP-08 弱网勾选同步（用户 · I1 · UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/shopping/items/sync-checked")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> syncChecked() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-08 弱网勾选同步");
    }

    /**
     * API-SHOP-09 取消计划菜谱（用户 · I1 · UC-08）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @DeleteMapping("/api/v1/shopping/recipes/{recipeId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> cancelRecipe(@PathVariable Long recipeId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SHOP-09 取消计划菜谱");
    }
}
