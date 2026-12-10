package cn.freshchef.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.Role;
import cn.freshchef.ledger.api.ExpenseAggregate;
import cn.freshchef.ledger.api.ExpenseCommand;
import cn.freshchef.ledger.api.ExpenseView;
import cn.freshchef.ledger.api.FoodAmountCommand;
import cn.freshchef.ledger.api.LedgerService;
import cn.freshchef.support.WebTestBase;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** API-LEDG-01～02 及双轨记账、幂等去重、补录金额与月度聚合测试。 */
class LedgerApiTest extends WebTestBase {

    @Autowired
    private LedgerService ledgerService;

    @Test
    void dailyAndExpenseListFilterAndIsolateByUser() throws Exception {
        String userA = uniqueName("ledga");
        String tokenA = registerUser(userA);
        long userIdA = userIdOf(userA);
        String userB = uniqueName("ledgb");
        String tokenB = registerUser(userB);
        long userIdB = userIdOf(userB);

        ledgerService.record(new ExpenseCommand(userIdA, 1001L, null,
                ItemType.FOOD, Category.VEGETABLE, new BigDecimal("18.50"), LocalDate.of(2026, 11, 2)));
        ledgerService.record(new ExpenseCommand(userIdA, 1002L, 2001L,
                ItemType.FOOD, Category.MEAT, new BigDecimal("42.00"), LocalDate.of(2026, 11, 2)));
        ledgerService.record(new ExpenseCommand(userIdA, null, 2002L,
                ItemType.NON_FOOD, Category.HOUSEHOLD, new BigDecimal("29.90"), LocalDate.of(2026, 11, 10)));
        ledgerService.record(new ExpenseCommand(userIdA, 1003L, null,
                ItemType.FOOD, Category.FRUIT, new BigDecimal("15.00"), LocalDate.of(2026, 12, 1)));
        ledgerService.record(new ExpenseCommand(userIdB, 1004L, null,
                ItemType.FOOD, Category.VEGETABLE, new BigDecimal("99.00"), LocalDate.of(2026, 11, 2)));

        mvc.perform(get("/api/v1/ledger/daily").param("month", "2026-11")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.monthFoodAmount").value("60.50"))
                .andExpect(jsonPath("$.data.monthNonFoodAmount").value("29.90"))
                .andExpect(jsonPath("$.data.days.length()").value(2))
                .andExpect(jsonPath("$.data.days[0].date").value("2026-11-02"))
                .andExpect(jsonPath("$.data.days[0].foodAmount").value("60.50"))
                .andExpect(jsonPath("$.data.days[0].nonFoodAmount").value("0.00"))
                .andExpect(jsonPath("$.data.days[0].totalAmount").value("60.50"))
                .andExpect(jsonPath("$.data.days[1].date").value("2026-11-10"))
                .andExpect(jsonPath("$.data.days[1].nonFoodAmount").value("29.90"));

        mvc.perform(get("/api/v1/ledger/expenses")
                        .param("month", "2026-11")
                        .param("page", "1")
                        .param("size", "2")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.sumAmount").value("90.40"))
                .andExpect(jsonPath("$.data.list.length()").value(2))
                .andExpect(jsonPath("$.data.list[0].expenseType").value("NON_FOOD"))
                .andExpect(jsonPath("$.data.list[0].origin").value("PRE_ENTRY"))
                .andExpect(jsonPath("$.data.list[1].origin").value("PRE_ENTRY"));

        mvc.perform(get("/api/v1/ledger/expenses")
                        .param("month", "2026-11")
                        .param("expenseType", "FOOD")
                        .param("category", "VEGETABLE")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.sumAmount").value("18.50"))
                .andExpect(jsonPath("$.data.list[0].origin").value("MANUAL"));

        mvc.perform(get("/api/v1/ledger/expenses")
                        .param("month", "2026-11")
                        .header("Authorization", bearer(tokenB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.sumAmount").value("99.00"));
    }

    @Test
    void recordIsIdempotentAndReviseKeepsPurchaseDate() throws Exception {
        String user = uniqueName("ledgid");
        registerUser(user);
        long userId = userIdOf(user);

        ExpenseView first = ledgerService.record(new ExpenseCommand(userId, 2001L, null,
                ItemType.FOOD, Category.EGG_DAIRY, new BigDecimal("12.00"), LocalDate.of(2026, 10, 5)));
        ExpenseView dupByFood = ledgerService.record(new ExpenseCommand(userId, 2001L, null,
                ItemType.FOOD, Category.EGG_DAIRY, new BigDecimal("88.00"), LocalDate.of(2026, 10, 6)));
        assertThat(dupByFood.expenseId()).isEqualTo(first.expenseId());
        assertThat(dupByFood.amount()).isEqualByComparingTo("12.00");

        ExpenseView nonFood = ledgerService.record(new ExpenseCommand(userId, null, 3001L,
                ItemType.NON_FOOD, Category.HOUSEHOLD, new BigDecimal("25.00"), LocalDate.of(2026, 10, 8)));
        ExpenseView dupByPre = ledgerService.record(new ExpenseCommand(userId, null, 3001L,
                ItemType.NON_FOOD, Category.HOUSEHOLD, new BigDecimal("99.00"), LocalDate.of(2026, 10, 9)));
        assertThat(dupByPre.expenseId()).isEqualTo(nonFood.expenseId());

        ledgerService.reviseFoodAmount(new FoodAmountCommand(userId, 2001L, null,
                Category.EGG_DAIRY, new BigDecimal("16.80"), LocalDate.of(2026, 12, 1)));
        ledgerService.reviseFoodAmount(new FoodAmountCommand(userId, 2002L, null,
                Category.FRUIT, new BigDecimal("0.00"), LocalDate.of(2026, 10, 12)));
        ledgerService.reviseFoodAmount(new FoodAmountCommand(userId, 2002L, null,
                Category.FRUIT, new BigDecimal("23.20"), LocalDate.of(2026, 10, 12)));

        ExpenseAggregate oct = ledgerService.aggregate(userId, YearMonth.of(2026, 10));
        assertThat(oct.foodCost()).isEqualByComparingTo("40.00");
        assertThat(oct.nonFoodCost()).isEqualByComparingTo("25.00");
        assertThat(oct.totalCost()).isEqualByComparingTo("65.00");
        assertThat(oct.categoryAmounts().get(Category.EGG_DAIRY)).isEqualByComparingTo("16.80");
        assertThat(oct.categoryAmounts().get(Category.FRUIT)).isEqualByComparingTo("23.20");
        assertThat(oct.categoryAmounts().get(Category.HOUSEHOLD)).isEqualByComparingTo("25.00");
    }

    @Test
    void ledgerValidatesParametersAndAuth() throws Exception {
        String token = registerUser(uniqueName("ledgval"));

        mvc.perform(get("/api/v1/ledger/daily").param("month", "2026-11"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/ledger/expenses").param("month", "2026-11"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/ledger/daily").param("month", "2026-11")
                        .header("Authorization", bearer(adminToken(Role.SYSTEM_ADMIN))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));

        mvc.perform(get("/api/v1/ledger/daily")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/ledger/daily").param("month", "2026/11")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/ledger/expenses").param("month", "2026-11").param("page", "0")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/ledger/expenses").param("month", "2026-11").param("size", "101")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
    }

    private long userIdOf(String username) {
        return jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, username);
    }
}
