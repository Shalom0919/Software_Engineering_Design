package cn.freshchef.recipe.application;

import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.inventory.api.DeductionPlan;
import cn.freshchef.inventory.api.FlowView;
import cn.freshchef.recipe.api.AuditRecipeCommand;
import cn.freshchef.recipe.api.IngredientPlan;
import cn.freshchef.recipe.api.MatchQuery;
import cn.freshchef.recipe.api.MatchView;
import cn.freshchef.recipe.api.OfficialRecipeCommand;
import cn.freshchef.recipe.api.RecipeConsumeCommand;
import cn.freshchef.recipe.api.RecipeDraftCommand;
import cn.freshchef.recipe.api.RecipePlanCommand;
import cn.freshchef.recipe.api.RecipeQuery;
import cn.freshchef.recipe.api.RecipeService;
import cn.freshchef.recipe.api.RecipeStatusCommand;
import cn.freshchef.recipe.api.RecipeView;
import cn.freshchef.recipe.api.TipCommand;
import cn.freshchef.recipe.api.TipQuery;
import cn.freshchef.recipe.api.TipView;
import org.springframework.stereotype.Service;

/** RecipeService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class RecipeServiceImpl implements RecipeService {

    @Override
    public Page<RecipeView> browse(RecipeQuery query) {
        throw new NotImplementedYetException("RecipeService.browse");
    }

    @Override
    public List<MatchView> match(Long userId, MatchQuery query) {
        throw new NotImplementedYetException("RecipeService.match");
    }

    @Override
    public IngredientPlan ingredients(Long userId, RecipePlanCommand cmd) {
        throw new NotImplementedYetException("RecipeService.ingredients");
    }

    @Override
    public DeductionPlan previewDeduction(Actor actor, RecipePlanCommand cmd) {
        throw new NotImplementedYetException("RecipeService.previewDeduction");
    }

    @Override
    public List<FlowView> consumeRecipe(Actor actor, RecipeConsumeCommand cmd) {
        throw new NotImplementedYetException("RecipeService.consumeRecipe");
    }

    @Override
    public Long submit(Actor actor, RecipeDraftCommand cmd) {
        throw new NotImplementedYetException("RecipeService.submit");
    }

    @Override
    public RecipeView audit(Actor admin, AuditRecipeCommand cmd) {
        throw new NotImplementedYetException("RecipeService.audit");
    }

    @Override
    public void saveTip(Actor admin, TipCommand cmd) {
        throw new NotImplementedYetException("RecipeService.saveTip");
    }

    @Override
    public RecipeView saveOfficial(Actor admin, OfficialRecipeCommand cmd) {
        throw new NotImplementedYetException("RecipeService.saveOfficial");
    }

    @Override
    public RecipeView changeStatus(Actor admin, RecipeStatusCommand cmd) {
        throw new NotImplementedYetException("RecipeService.changeStatus");
    }

    @Override
    public Page<TipView> tips(TipQuery query) {
        throw new NotImplementedYetException("RecipeService.tips");
    }

    @Override
    public void deleteTip(Actor admin, Long tipId) {
        throw new NotImplementedYetException("RecipeService.deleteTip");
    }
}
