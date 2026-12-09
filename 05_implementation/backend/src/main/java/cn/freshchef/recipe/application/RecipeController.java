package cn.freshchef.recipe.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.PermitAnonymous;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.recipe.api.RecipeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * RecipeController：承接 API-RCP-01～07（01～04 匿名可访问）。
 * 只做身份提取、参数校验与响应包装，业务在 RecipeService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class RecipeController {

    private final RecipeService service;

    public RecipeController(RecipeService service) {
        this.service = service;
    }

    /**
     * API-RCP-01 公开菜谱列表与搜索（游客/用户 · I1 · UC-11a）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/recipe/recipes")
    @PermitAnonymous
    public ApiResponse<Object> listRecipes() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-01 公开菜谱列表与搜索");
    }

    /**
     * API-RCP-02 菜谱详情（游客/用户 · I1 · UC-07、UC-11a）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/recipe/recipes/{recipeId}")
    @PermitAnonymous
    public ApiResponse<Object> getRecipe(@PathVariable Long recipeId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-02 菜谱详情");
    }

    /**
     * API-RCP-03 保鲜常识列表（游客/用户 · I1 · UC-11a）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/recipe/tips")
    @PermitAnonymous
    public ApiResponse<Object> listTips() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-03 保鲜常识列表");
    }

    /**
     * API-RCP-04 保鲜常识详情（游客/用户 · I1 · UC-11a）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/recipe/tips/{tipId}")
    @PermitAnonymous
    public ApiResponse<Object> getTip(@PathVariable Long tipId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-04 保鲜常识详情");
    }

    /**
     * API-RCP-05 本地临期加权匹配（用户 · I1 · UC-07）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/recipe/match")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> matchRecipes() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-05 本地临期加权匹配");
    }

    /**
     * API-RCP-06 按菜谱扣减预览（用户 · I1 · UC-07）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/recipe/recipes/{recipeId}/deduction-preview")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> previewDeduction(@PathVariable Long recipeId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-06 按菜谱扣减预览");
    }

    /**
     * API-RCP-07 确认按菜谱扣减（用户 · I1 · UC-07）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/recipe/recipes/{recipeId}/deduction")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> confirmDeduction(@PathVariable Long recipeId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-07 确认按菜谱扣减");
    }
}
