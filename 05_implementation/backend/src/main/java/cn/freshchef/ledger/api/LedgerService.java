package cn.freshchef.ledger.api;

import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;

/**
 * ledger 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface LedgerService {

    /** 写食品或日用品支出；同一食材或预录入条目只记一次（food_id、pre_entry_item_id 唯一），重复调用返回原记录。 */
    ExpenseView record(ExpenseCommand cmd);

    /** 按 foodId 更新或补建食品账；沿用原购买日期，加入调用方事务。 */
    void reviseFoodAmount(FoodAmountCommand cmd);

    /** PRE-04 重试时按来源条目编号升序返回已记账的支出编号。 */
    List<Long> confirmedExpenseIds(Long userId, List<Long> preIds);

    /** 提供食品/日用品、品类金额汇总，供 report 使用。 */
    ExpenseAggregate aggregate(Long userId, YearMonth month);

    /** 带 userId、日期区间和品类条件查询。 */
    Page<ExpenseView> list(Actor actor, ExpenseQuery query);

    /** 按购买日期汇总食品与日用支出（API-LEDG-01）。 */
    List<DailyExpense> daily(Actor actor, YearMonth month);

    /**
     * 供 report 的 J3 归档分页遍历：按购买日期返回当月有支出的用户编号，升序，每页不超过 500 个。
     * cursor 首次传 null，之后传上一页最后一个 userId。
     */
    List<Long> activeUsers(YearMonth month, Long cursor, int size);
}
