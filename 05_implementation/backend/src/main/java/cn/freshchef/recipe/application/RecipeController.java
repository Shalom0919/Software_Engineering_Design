package cn.freshchef.recipe.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.PermitAnonymous;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.recipe.api.RecipeQuery;
import cn.freshchef.recipe.api.RecipeService;
import cn.freshchef.recipe.api.RecipeView;
import cn.freshchef.recipe.api.TipQuery;
import cn.freshchef.recipe.api.TipView;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    /** API-RCP-01 公开菜谱列表与搜索（游客/用户 · I1 · UC-11a）。 */
    @GetMapping("/api/v1/recipe/recipes")
    @PermitAnonymous
    public ApiResponse<Page<RecipeView>> listRecipes(@Valid RecipeQuery query) {
        query.setRecipeId(null);
        query.setAdminView(false);
        return ApiResponse.ok(service.browse(query));
    }

    /** API-RCP-02 菜谱详情（游客/用户 · I1 · UC-07、UC-11a）。 */
    @GetMapping("/api/v1/recipe/recipes/{recipeId}")
    @PermitAnonymous
    public ApiResponse<RecipeView> getRecipe(@PathVariable Long recipeId,
                                             @RequestParam(required = false) Integer servings) {
        if (servings != null && (servings < 1 || servings > 10)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "目标份数须在 1～10 之间");
        }
        RecipeQuery query = new RecipeQuery();
        query.setRecipeId(recipeId);
        query.setServings(servings);
        query.setAdminView(false);
        Actor actor = ActorContext.get();
        if (actor != null && actor.role() == Role.USER) {
            query.setViewerUserId(actor.userId());
        }
        return ApiResponse.ok(service.browse(query).list().get(0));
    }

    /** API-RCP-03 保鲜常识列表（游客/用户 · I1 · UC-11a）。 */
    @GetMapping("/api/v1/recipe/tips")
    @PermitAnonymous
    public ApiResponse<Page<TipView>> listTips(@Valid TipQuery query) {
        query.setTipId(null);
        query.setAdminView(false);
        return ApiResponse.ok(service.tips(query));
    }

    /** API-RCP-04 保鲜常识详情（游客/用户 · I1 · UC-11a）。 */
    @GetMapping("/api/v1/recipe/tips/{tipId}")
    @PermitAnonymous
    public ApiResponse<TipView> getTip(@PathVariable Long tipId) {
        TipQuery query = new TipQuery();
        query.setTipId(tipId);
        query.setAdminView(false);
        return ApiResponse.ok(service.tips(query).list().get(0));
    }

    /**
     * API-RCP-05 本地临期加权匹配（用户 · I1 · UC-07）。
     * 依赖 inventory 的 FoodSnapshot 字段，待成员 B 补全后实现。
     */
    @PostMapping("/api/v1/recipe/match")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> matchRecipes() {
        throw new NotImplementedYetException("API-RCP-05 本地临期加权匹配");
    }

    /**
     * API-RCP-06 按菜谱扣减预览（用户 · I1 · UC-07）。
     * 依赖 inventory 的 FoodSnapshot / DeductionPlan 字段，待成员 B 补全后实现。
     */
    @PostMapping("/api/v1/recipe/recipes/{recipeId}/deduction-preview")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> previewDeduction(@PathVariable Long recipeId) {
        throw new NotImplementedYetException("API-RCP-06 按菜谱扣减预览");
    }

    /**
     * API-RCP-07 确认按菜谱扣减（用户 · I1 · UC-07）。
     * 依赖 inventory 的 DeductionPlan / FlowView 字段，待成员 B 补全后实现。
     */
    @PostMapping("/api/v1/recipe/recipes/{recipeId}/deduction")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> confirmDeduction(@PathVariable Long recipeId) {
        throw new NotImplementedYetException("API-RCP-07 确认按菜谱扣减");
    }
}
