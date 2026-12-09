package cn.freshchef.recipe.api;

import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;
import cn.freshchef.inventory.api.DeductionPlan;
import cn.freshchef.inventory.api.FlowView;

/**
 * recipe 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface RecipeService {

    /** 匿名只返回 PUBLISHED；详情、搜索和保鲜常识同样过滤发布状态。 */
    Page<RecipeView> browse(RecipeQuery query);

    /** 先过滤忌口，再计算食材命中与黄/红加权，返回缺料及评分依据。 */
    List<MatchView> match(Long userId, MatchQuery query);

    /** 按当前人数/servings 缩放；适量项只判断存在性；供 shopping 查询。 */
    IngredientPlan ingredients(Long userId, RecipePlanCommand cmd);

    /** 按过期日期先到先用生成库存扣减预览，携带批次读版本/数量快照。 */
    DeductionPlan previewDeduction(Actor actor, RecipePlanCommand cmd);

    /** 确认用户修改后的预览后调用 inventory.consumePlan；不跨表写库存。 */
    List<FlowView> consumeRecipe(Actor actor, RecipeConsumeCommand cmd);

    /** 创建/编辑本人草稿，提交后置 PENDING；community 可通过公开接口编排投稿。 */
    Long submit(Actor actor, RecipeDraftCommand cmd);

    /** 校验 CONTENT_ADMIN、version 和原状态；驳回/下架原因至少 5 字；发布同步审核结果事件供 notify 保存。 */
    RecipeView audit(Actor admin, AuditRecipeCommand cmd);

    /** 由内容管理员维护 freshness_tip；可空关联字典 id，不改字典。 */
    void saveTip(Actor admin, TipCommand cmd);

    /** 新增或按 version 修改官方菜谱；配料按名称匹配字典（API-RCP-09、10）。 */
    RecipeView saveOfficial(Actor admin, OfficialRecipeCommand cmd);

    /** 按 version 上下架或设精选；下架用户投稿时发布结果事件（API-RCP-11）。 */
    RecipeView changeStatus(Actor admin, RecipeStatusCommand cmd);

    /** 匿名只返回已发布常识；管理端可见全部（API-RCP-03、04、12）。 */
    Page<TipView> tips(TipQuery query);

    /** 逻辑删除保鲜常识（API-RCP-15）。 */
    void deleteTip(Actor admin, Long tipId);
}
