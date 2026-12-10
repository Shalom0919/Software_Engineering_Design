package cn.freshchef.ledger.api;

import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import jakarta.validation.constraints.NotNull;
import java.time.YearMonth;
import lombok.Getter;
import lombok.Setter;

/**
 * 账单明细查询条件（API-LEDG-02）。
 */
@Getter
@Setter
public class ExpenseQuery extends PageQuery {

    @NotNull
    private YearMonth month;

    private ItemType expenseType;

    private Category category;
}
