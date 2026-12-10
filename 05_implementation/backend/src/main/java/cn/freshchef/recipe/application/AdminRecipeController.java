package cn.freshchef.recipe.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.recipe.api.OfficialRecipeCommand;
import cn.freshchef.recipe.api.RecipeQuery;
import cn.freshchef.recipe.api.RecipeService;
import cn.freshchef.recipe.api.RecipeStatusCommand;
import cn.freshchef.recipe.api.RecipeView;
import cn.freshchef.recipe.api.TipCommand;
import cn.freshchef.recipe.api.TipQuery;
import cn.freshchef.recipe.api.TipView;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * AdminRecipeController：承接 API-RCP-08～15（CONTENT_ADMIN 专用）。
 * 只做身份提取、参数校验与响应包装，业务在 RecipeService 中完成（详细设计 5.1、5.2）。
 */
@RestController
@RequireRoles({Role.CONTENT_ADMIN})
public class AdminRecipeController {

    private final RecipeService service;

    public AdminRecipeController(RecipeService service) {
        this.service = service;
    }

    /** API-RCP-08 管理端菜谱列表。 */
    @GetMapping("/api/v1/admin/recipe/recipes")
    public ApiResponse<Page<RecipeView>> adminListRecipes(@Valid RecipeQuery query) {
        query.setRecipeId(null);
        query.setAdminView(true);
        return ApiResponse.ok(service.browse(query));
    }

    /** API-RCP-09 新增官方菜谱。 */
    @PostMapping("/api/v1/admin/recipe/recipes")
    public ApiResponse<Map<String, Object>> createOfficialRecipe(@Valid @RequestBody OfficialRecipeCommand cmd) {
        cmd.setRecipeId(null);
        RecipeView created = service.saveOfficial(ActorContext.require(), cmd);
        return ApiResponse.ok(Map.of(
                "recipeId", created.getRecipeId(),
                "auditStatus", created.getAuditStatus(),
                "version", created.getVersion()));
    }

    /** API-RCP-10 修改官方菜谱。 */
    @PutMapping("/api/v1/admin/recipe/recipes/{recipeId}")
    public ApiResponse<Map<String, Object>> updateOfficialRecipe(@PathVariable Long recipeId,
                                                                 @Valid @RequestBody OfficialRecipeCommand cmd) {
        cmd.setRecipeId(recipeId);
        RecipeView updated = service.saveOfficial(ActorContext.require(), cmd);
        return ApiResponse.ok(Map.of(
                "recipeId", updated.getRecipeId(),
                "version", updated.getVersion()));
    }

    /** API-RCP-11 上下架与精选。 */
    @PatchMapping("/api/v1/admin/recipe/recipes/{recipeId}/status")
    public ApiResponse<Map<String, Object>> changeRecipeStatus(@PathVariable Long recipeId,
                                                               @Valid @RequestBody RecipeStatusCommand cmd) {
        cmd.setRecipeId(recipeId);
        RecipeView updated = service.changeStatus(ActorContext.require(), cmd);
        return ApiResponse.ok(Map.of(
                "recipeId", updated.getRecipeId(),
                "auditStatus", updated.getAuditStatus(),
                "featured", updated.getFeatured(),
                "version", updated.getVersion()));
    }

    /** API-RCP-12 管理端保鲜常识列表。 */
    @GetMapping("/api/v1/admin/recipe/tips")
    public ApiResponse<Page<TipView>> adminListTips(@Valid TipQuery query) {
        query.setTipId(null);
        query.setAdminView(true);
        return ApiResponse.ok(service.tips(query));
    }

    /** API-RCP-13 新增保鲜常识。 */
    @PostMapping("/api/v1/admin/recipe/tips")
    public ApiResponse<Map<String, Object>> createTip(@Valid @RequestBody TipCommand cmd) {
        cmd.setTipId(null);
        service.saveTip(ActorContext.require(), cmd);
        return ApiResponse.ok(Map.of("tipId", cmd.getTipId()));
    }

    /** API-RCP-14 修改保鲜常识。 */
    @PutMapping("/api/v1/admin/recipe/tips/{tipId}")
    public ApiResponse<Map<String, Object>> updateTip(@PathVariable Long tipId,
                                                      @Valid @RequestBody TipCommand cmd) {
        cmd.setTipId(tipId);
        service.saveTip(ActorContext.require(), cmd);
        return ApiResponse.ok(Map.of("tipId", tipId));
    }

    /** API-RCP-15 删除保鲜常识（逻辑删除）。 */
    @DeleteMapping("/api/v1/admin/recipe/tips/{tipId}")
    public ApiResponse<Void> deleteTip(@PathVariable Long tipId) {
        service.deleteTip(ActorContext.require(), tipId);
        return ApiResponse.ok();
    }
}
