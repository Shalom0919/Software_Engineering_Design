package cn.freshchef.community.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.community.api.CommunityService;
import cn.freshchef.community.api.FavoriteCommand;
import cn.freshchef.community.api.FavoriteQuery;
import cn.freshchef.community.api.FavoriteView;
import cn.freshchef.community.api.HandleTicketCommand;
import cn.freshchef.community.api.PostPage;
import cn.freshchef.community.api.PostQuery;
import cn.freshchef.community.api.ReportCommand;
import cn.freshchef.recipe.api.AuditRecipeCommand;
import cn.freshchef.recipe.api.RecipeDraftCommand;
import cn.freshchef.recipe.api.RecipeView;
import org.springframework.stereotype.Service;

/** CommunityService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class CommunityServiceImpl implements CommunityService {

    @Override
    public FavoriteView favorite(Actor actor, FavoriteCommand cmd) {
        throw new NotImplementedYetException("CommunityService.favorite");
    }

    @Override
    public void unfavorite(Actor actor, Long favoriteId) {
        throw new NotImplementedYetException("CommunityService.unfavorite");
    }

    @Override
    public Page<FavoriteView> favorites(Actor actor, FavoriteQuery query) {
        throw new NotImplementedYetException("CommunityService.favorites");
    }

    @Override
    public Long submitRecipe(Actor actor, RecipeDraftCommand cmd) {
        throw new NotImplementedYetException("CommunityService.submitRecipe");
    }

    @Override
    public PostPage myPosts(Actor actor, PostQuery query) {
        throw new NotImplementedYetException("CommunityService.myPosts");
    }

    @Override
    public RecipeView auditPost(Actor admin, AuditRecipeCommand cmd) {
        throw new NotImplementedYetException("CommunityService.auditPost");
    }

    @Override
    public Long report(Actor actor, ReportCommand cmd) {
        throw new NotImplementedYetException("CommunityService.report");
    }

    @Override
    public void handle(Actor admin, HandleTicketCommand cmd) {
        throw new NotImplementedYetException("CommunityService.handle");
    }
}
