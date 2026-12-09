package cn.freshchef.community.api;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;
import cn.freshchef.recipe.api.AuditRecipeCommand;
import cn.freshchef.recipe.api.RecipeDraftCommand;
import cn.freshchef.recipe.api.RecipeView;

/**
 * community 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface CommunityService {

    /** 公开菜谱按 id 收藏；AI 菜品通过 aichef 读取并保存独立快照，按对象唯一约束去重。 */
    FavoriteView favorite(Actor actor, FavoriteCommand cmd);

    /** 删除本人收藏；目标下架时仍允许取消。 */
    void unfavorite(Actor actor, Long favoriteId);

    /** 合并展示公开菜谱与 AI 菜品快照，标注已下架（API-COMM-03）。 */
    Page<FavoriteView> favorites(Actor actor, FavoriteQuery query);

    /** 委托 recipe 创建/提交投稿，community 不写 recipe 表。 */
    Long submitRecipe(Actor actor, RecipeDraftCommand cmd);

    /** 经 recipe 查询本人投稿及各状态计数（API-COMM-05）。 */
    PostPage myPosts(Actor actor, PostQuery query);

    /** 委托 recipe.audit 完成按 version 的状态变更；作者通知由 recipe 发布的状态变更事件经 notify 落库（API-COMM-07、08）。 */
    RecipeView auditPost(Actor admin, AuditRecipeCommand cmd);

    /** 验证目标公开菜谱，记录举报人和原因后创建 OPEN 工单。 */
    Long report(Actor actor, ReportCommand cmd);

    /** 校验工单版本；核实时调用 recipe 下架，更新工单和 notify 站内结果在同一数据库事务提交。 */
    void handle(Actor admin, HandleTicketCommand cmd);
}
