package cn.freshchef.aichef.api;

import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.inventory.api.DeductionPlan;

/**
 * aichef 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface AiChefService {

    /** 同 requestId 去重；读取库存/人数/忌口，额度计数加 1，调用 LlmGateway；校验后先存历史再返回。 */
    AiPlanView generate(Actor actor, AiGenerateCommand cmd);

    /** 只读取本人未删除记录；支持详情和回看。 */
    Page<AiPlanView> history(Actor actor, PageQuery query);

    /** 向 shopping 提供已保存菜品缺料；向 community 提供收藏快照。 */
    List<IngredientView> ingredients(Long userId, Long recordId, String dishKey);

    /** 只接受基线反馈枚举并更新本人记录。 */
    void feedback(Actor actor, AiFeedbackCommand cmd);

    /** 逻辑删除；不级联删除 community 已保存的 AI 菜品快照。 */
    void deleteHistory(Actor actor, Long recordId);

    /** 经 integration 读取当日上限、已用与剩余次数（API-AI-08）。 */
    QuotaView quota(Actor actor);

    /** 根据已存菜品和 inventory 快照生成可确认扣减计划；确认时委托 inventory。 */
    DeductionPlan preview(Actor actor, AiSelectionCommand cmd);
}
