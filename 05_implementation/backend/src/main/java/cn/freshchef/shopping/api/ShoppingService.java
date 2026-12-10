package cn.freshchef.shopping.api;

import java.util.List;
import cn.freshchef.aichef.api.AiSelectionCommand;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.event.BatchConfirmed;
import cn.freshchef.preentry.api.BatchView;
import cn.freshchef.recipe.api.RecipePlanCommand;

/**
 * shopping 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface ShoppingService {

    /** 读取 recipe 用料，按选择扣除已有库存；单位可换算才合并，保存菜谱贡献量。 */
    List<ShoppingView> addFromRecipes(Actor actor, RecipePlanCommand cmd);

    /** 读取 aichef 已保存方案，导入缺料，来源 AI_PLAN 并记录 aiRecordId。 */
    List<ShoppingView> addFromAi(Actor actor, AiSelectionCommand cmd);

    /** 支持食品与日用品；校验基本单位与数量。 */
    ShoppingView saveManual(Actor actor, ShoppingCommand cmd);

    /** 经 profile、inventory、report、sysadmin 获取人数、耗速、建议和默认保质期；现算 estimatedDays。 */
    List<ShoppingView> list(Actor actor);

    /** 只同步 TO_BUY/BOUGHT 勾选；已入库或已移除的条目不改动，返回每项是否接受及当前状态。 */
    SyncResult syncChecked(Actor actor, CheckedSyncCommand cmd);

    /** 修改 TO_BUY/BOUGHT 条目的数量或置 REMOVED（API-SHOP-05、07）。 */
    ShoppingView updateItem(Actor actor, ShoppingUpdateCommand cmd);

    /** 锁选择项，校验 BOUGHT 且无活动批次；调用 preentry.fromShopping，关联批次后等待确认。 */
    BatchView transfer(Actor actor, ShoppingTransferCommand cmd);

    /** 同步事务监听；仅对事件中已确认来源项更新 STOCKED，验证用户与批次一致，重复事件无副作用。 */
    void onBatchConfirmed(BatchConfirmed event);

    /** 按 shopping_item_recipe 贡献量回减，归零先提示用户是否移除；返回受影响的清单项。 */
    List<ShoppingView> removeRecipe(Actor actor, Long recipeId);
}
