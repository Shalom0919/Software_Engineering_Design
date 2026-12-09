package cn.freshchef.recipe.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.recipe.api.RecipeService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AdminRecipeController：承接 API-RCP-08～15（CONTENT_ADMIN 专用）。
 * 只做身份提取、参数校验与响应包装，业务在 RecipeService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class AdminRecipeController {

    private final RecipeService service;

    public AdminRecipeController(RecipeService service) {
        this.service = service;
    }

    /**
     * API-RCP-08 管理端菜谱列表（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/admin/recipe/recipes")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> adminListRecipes() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-08 管理端菜谱列表");
    }

    /**
     * API-RCP-09 新增官方菜谱（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/admin/recipe/recipes")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> createOfficialRecipe() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-09 新增官方菜谱");
    }

    /**
     * API-RCP-10 修改官方菜谱（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PutMapping("/api/v1/admin/recipe/recipes/{recipeId}")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> updateOfficialRecipe(@PathVariable Long recipeId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-10 修改官方菜谱");
    }

    /**
     * API-RCP-11 上下架与精选（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PatchMapping("/api/v1/admin/recipe/recipes/{recipeId}/status")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> changeRecipeStatus(@PathVariable Long recipeId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-11 上下架与精选");
    }

    /**
     * API-RCP-12 管理端保鲜常识列表（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/admin/recipe/tips")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> adminListTips() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-12 管理端保鲜常识列表");
    }

    /**
     * API-RCP-13 新增保鲜常识（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/admin/recipe/tips")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> createTip() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-13 新增保鲜常识");
    }

    /**
     * API-RCP-14 修改保鲜常识（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PutMapping("/api/v1/admin/recipe/tips/{tipId}")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> updateTip(@PathVariable Long tipId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-14 修改保鲜常识");
    }

    /**
     * API-RCP-15 删除保鲜常识（内容管理员 · I1 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @DeleteMapping("/api/v1/admin/recipe/tips/{tipId}")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> deleteTip(@PathVariable Long tipId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-RCP-15 删除保鲜常识");
    }
}
