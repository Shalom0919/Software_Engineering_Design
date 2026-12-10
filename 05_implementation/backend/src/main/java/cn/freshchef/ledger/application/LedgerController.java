package cn.freshchef.ledger.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.ledger.api.DailyExpense;
import cn.freshchef.ledger.api.ExpenseAggregate;
import cn.freshchef.ledger.api.ExpenseQuery;
import cn.freshchef.ledger.api.ExpenseView;
import cn.freshchef.ledger.api.LedgerService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * LedgerController：承接 API-LEDG-01～02（只读）。
 * 只做身份提取、参数校验与响应包装，业务在 LedgerService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class LedgerController {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final LedgerService service;

    public LedgerController(LedgerService service) {
        this.service = service;
    }

    /** API-LEDG-01 按日消费汇总（用户 · I1 · UC-10）。 */
    @GetMapping("/api/v1/ledger/daily")
    @RequireRoles({Role.USER})
    public ApiResponse<DailyResponse> daily(@RequestParam YearMonth month) {
        Actor actor = ActorContext.require();
        List<DailyExpense> days = service.daily(actor, month);
        BigDecimal monthFood = days.stream().map(DailyExpense::foodAmount).reduce(ZERO, BigDecimal::add);
        BigDecimal monthNonFood = days.stream().map(DailyExpense::nonFoodAmount).reduce(ZERO, BigDecimal::add);
        return ApiResponse.ok(new DailyResponse(days, monthFood, monthNonFood));
    }

    /** API-LEDG-02 账单明细（用户 · I1 · UC-10）。 */
    @GetMapping("/api/v1/ledger/expenses")
    @RequireRoles({Role.USER})
    public ApiResponse<ExpensePageResponse> listExpenses(@Valid @ModelAttribute ExpenseQuery query) {
        Actor actor = ActorContext.require();
        Page<ExpenseView> page = service.list(actor, query);
        BigDecimal sumAmount = computeSumAmount(actor.userId(), query);
        return ApiResponse.ok(new ExpensePageResponse(page.list(), page.total(), sumAmount));
    }

    private BigDecimal computeSumAmount(Long userId, ExpenseQuery query) {
        ExpenseAggregate agg = service.aggregate(userId, query.getMonth());
        ItemType type = query.getExpenseType();
        Category category = query.getCategory();
        if (category != null) {
            boolean isHousehold = category == Category.HOUSEHOLD;
            if ((type == ItemType.FOOD && isHousehold) || (type == ItemType.NON_FOOD && !isHousehold)) {
                return ZERO;
            }
            return agg.categoryAmounts().getOrDefault(category, ZERO);
        }
        if (type == ItemType.FOOD) {
            return agg.foodCost();
        }
        if (type == ItemType.NON_FOOD) {
            return agg.nonFoodCost();
        }
        return agg.totalCost();
    }

    public record DailyResponse(List<DailyExpense> days, BigDecimal monthFoodAmount, BigDecimal monthNonFoodAmount) {
    }

    public record ExpensePageResponse(List<ExpenseView> list, long total, BigDecimal sumAmount) {
    }
}
