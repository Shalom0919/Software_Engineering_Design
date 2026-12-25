package cn.freshchef.inventory.api;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;

/**
 * inventory 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface InventoryService {

    /** 创建库存并由 ledger 记食品账；金额为 0 可不记账，后续补录时由 ledger 按 foodId 补建。 */
    FoodView addManual(Actor actor, FoodCommand cmd);

    /** 按分区、品类、状态筛选，默认按紧急度与过期日排序（API-INV-01）。 */
    Page<FoodView> list(Actor actor, FoodQuery query);

    /** 按分区与状态计数，并统计超过 14 天未核对的调料（API-INV-02）。 */
    InventoryOverview overview(Actor actor);

    /** 查字典与人数，给出建议过期日和 T_{\text{est}}，不写库（API-INV-03）。 */
    FoodEstimate estimate(Actor actor, EstimateQuery query);

    /** 仅供 preentry 已复核条目在现有事务内调用；写库存并调用 ledger，禁止再由 preentry 重复记食品账。 */
    FoodView acceptConfirmed(ConfirmedFood cmd);

    /** 校验数量和单位、锁定库存、条件扣减，写 ConsumptionLog，余量归零转 CONSUMED。 */
    FlowView consume(Actor actor, ConsumeCommand cmd);

    /** 核销数量并记录 WASTE、金额和份数；余量归零转 DISCARDED。 */
    FlowView discard(Actor actor, DiscardCommand cmd);

    /** 仅调料；按四档换算新余量，差额记 CONSUME 流水（API-INV-08）。 */
    FlowView updateLevel(Actor actor, LevelCommand cmd);

    /** 只撤销该批最近一条、当日的流水：删流水、恢复余量与状态（API-INV-09）。 */
    FoodView revoke(Actor actor, Long logId);

    /** 供 recipe/aichef 编排；单事务内逐批条件扣减，任一批不足整体回滚。 */
    List<FlowView> consumePlan(Actor actor, DeductionPlan plan);

    /** 修改分区/日期时重算状态；补录金额时同事务更新 ledger，原购买月份保持不变。 */
    FoodView update(Actor actor, FoodUpdateCommand cmd);

    /** J1 调用：按分区批量 CASE 更新非终态食材的日期状态，返回更新条数。 */
    BatchProgress transitBatch(LocalDate today);

    /** 公开库存快照；菜谱计算排除超期和终态，临期列表另保留超期展示。 */
    List<FoodSnapshot> listAvailable(Long userId);

    /** J2 按提醒日和最新分区阈值筛选红色批次。 */
    List<String> listUrgentNames(Long userId, LocalDate today);

    /** PRE-04 重试时按来源条目编号升序返回已入库食材编号。 */
    List<Long> confirmedFoodIds(Long userId, List<Long> preIds);

    /** J3 按流转时间分页查活跃用户，游标为上一页末位用户编号。 */
    List<Long> activeUsers(YearMonth month, Long cursor, int size);

    /** 向 report 暴露流水汇总；向 shopping 提供耗速统计，禁止跨模块直接访问流水表。 */
    FlowAggregate aggregateFlows(Long userId, YearMonth month);
}
