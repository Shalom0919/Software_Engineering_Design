package cn.freshchef.ledger.application;

import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.ledger.api.DailyExpense;
import cn.freshchef.ledger.api.ExpenseAggregate;
import cn.freshchef.ledger.api.ExpenseCommand;
import cn.freshchef.ledger.api.ExpenseQuery;
import cn.freshchef.ledger.api.ExpenseView;
import cn.freshchef.ledger.api.FoodAmountCommand;
import cn.freshchef.ledger.api.LedgerService;
import org.springframework.stereotype.Service;

/** LedgerService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class LedgerServiceImpl implements LedgerService {

    @Override
    public ExpenseView record(ExpenseCommand cmd) {
        throw new NotImplementedYetException("LedgerService.record");
    }

    @Override
    public void reviseFoodAmount(FoodAmountCommand cmd) {
        throw new NotImplementedYetException("LedgerService.reviseFoodAmount");
    }

    @Override
    public ExpenseAggregate aggregate(Long userId, YearMonth month) {
        throw new NotImplementedYetException("LedgerService.aggregate");
    }

    @Override
    public Page<ExpenseView> list(Actor actor, ExpenseQuery query) {
        throw new NotImplementedYetException("LedgerService.list");
    }

    @Override
    public List<DailyExpense> daily(Actor actor, YearMonth month) {
        throw new NotImplementedYetException("LedgerService.daily");
    }
}
