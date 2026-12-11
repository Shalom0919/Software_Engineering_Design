package cn.freshchef.recipe.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.PermitAnonymous;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.inventory.api.DeductionPlan;
import cn.freshchef.inventory.api.FlowView;
import cn.freshchef.recipe.api.MatchQuery;
import cn.freshchef.recipe.api.MatchView;
import cn.freshchef.recipe.api.RecipeConsumeCommand;
import cn.freshchef.recipe.api.RecipePlanCommand;
import cn.freshchef.recipe.api.RecipeQuery;
import cn.freshchef.recipe.api.RecipeService;
import cn.freshchef.recipe.api.RecipeView;
import cn.freshchef.recipe.api.TipQuery;
import cn.freshchef.recipe.api.TipView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    /** API-RCP-05 本地临期加权匹配（用户 · I1 · UC-07）。 */
    @PostMapping("/api/v1/recipe/match")
    @RequireRoles({Role.USER})
    public ApiResponse<MatchPage> matchRecipes(
            @RequestBody(required = false) @Valid MatchQuery query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BizException(ErrorCode.PARAM_INVALID, "分页参数不合法");
        }
        Actor actor = ActorContext.require();
        List<MatchView> all = service.match(actor.userId(), query == null ? new MatchQuery() : query);
        String matchMode = all.isEmpty() ? "PARTIAL" : all.get(0).getMatchMode();
        int fromIndex = Math.min((page - 1) * size, all.size());
        int toIndex = Math.min(fromIndex + size, all.size());
        return ApiResponse.ok(new MatchPage(matchMode, all.subList(fromIndex, toIndex), all.size()));
    }

    /** API-RCP-06 按菜谱扣减预览（用户 · I1 · UC-07）。 */
    @PostMapping("/api/v1/recipe/recipes/{recipeId}/deduction-preview")
    @RequireRoles({Role.USER})
    public ApiResponse<DeductionPlan> previewDeduction(
            @PathVariable Long recipeId,
            @RequestBody(required = false) @Valid PreviewRequest body) {
        RecipePlanCommand cmd = new RecipePlanCommand();
        cmd.setRecipeId(recipeId);
        if (body != null) {
            cmd.setServings(body.servings());
        }
        return ApiResponse.ok(service.previewDeduction(ActorContext.require(), cmd));
    }

    /** API-RCP-07 确认按菜谱扣减（用户 · I1 · UC-07）。 */
    @PostMapping("/api/v1/recipe/recipes/{recipeId}/deduction")
    @RequireRoles({Role.USER})
    public ApiResponse<DeductionResult> confirmDeduction(
            @PathVariable Long recipeId,
            @Valid @RequestBody RecipeConsumeCommand cmd) {
        cmd.setRecipeId(recipeId);
        List<FlowView> flows = service.consumeRecipe(ActorContext.require(), cmd);
        List<Long> logIds = flows.stream().map(FlowView::getLogId).toList();
        List<FoodAfterDeduction> foods = flows.stream()
                .map(f -> new FoodAfterDeduction(f.getFoodId(), f.getRemainingQuantity(), f.getStatus()))
                .toList();
        return ApiResponse.ok(new DeductionResult(logIds, foods));
    }

    public record MatchPage(String matchMode, List<MatchView> list, long total) {
    }

    public record PreviewRequest(@Min(1) @Max(10) Integer servings) {
    }

    public record FoodAfterDeduction(Long foodId, BigDecimal remainingQuantity, FoodStatus status) {
    }

    public record DeductionResult(List<Long> logIds, List<FoodAfterDeduction> foods) {
    }
}
