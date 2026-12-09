package cn.freshchef.ledger.api;

import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;

/**
 * ledger 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface LedgerService {

    /** 按唯一 sourceKey 写食品或日用品支出；同来源同内容返回原记录，冲突内容拒绝。 */
    ExpenseView record(ExpenseCommand cmd);

    /** 按 foodId 更新或补建食品账；沿用原购买日期，加入调用方事务。 */
    void reviseFoodAmount(FoodAmountCommand cmd);

    /** 提供食品/日用品、品类金额汇总，供 report 使用。 */
    ExpenseAggregate aggregate(Long userId, YearMonth month);

    /** 带 userId、日期区间和品类条件查询。 */
    Page<ExpenseView> list(Actor actor, ExpenseQuery query);

    /** 按购买日期汇总食品与日用支出（API-LEDG-01）。 */
    List<DailyExpense> daily(Actor actor, YearMonth month);
}
