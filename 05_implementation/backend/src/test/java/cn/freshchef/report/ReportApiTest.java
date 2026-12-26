package cn.freshchef.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.inventory.api.ConsumeCommand;
import cn.freshchef.inventory.api.DiscardCommand;
import cn.freshchef.inventory.api.FoodCommand;
import cn.freshchef.inventory.api.FoodView;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.ledger.api.ExpenseCommand;
import cn.freshchef.ledger.api.LedgerService;
import cn.freshchef.report.api.ReportService;
import cn.freshchef.support.WebTestBase;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** API-RPT-01～04 与 J3 归档测试：实时月报、归档快照、减量建议与参数校验。 */
class ReportApiTest extends WebTestBase {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private ReportService reportService;

    @Test
    void currentMonthReportUsesLiveAggregates() throws Exception {
        String username = uniqueName("rptlive");
        String token = registerUser(username);
        long userId = userIdOf(username);
        Actor actor = new Actor(userId, Role.USER, "test");
        LocalDate today = LocalDate.now();

        FoodView food = inventoryService.addManual(actor, food("番茄", "1000", "30.00",
                today, today.plusDays(3)));
        inventoryService.consume(actor, consume(food.getFoodId(), "400", "rpt-consume"));
        inventoryService.discard(actor, discard(food.getFoodId(), "100", "rpt-discard"));
        ledgerService.record(new ExpenseCommand(userId, null, userId * 1000 + 1,
                ItemType.NON_FOOD, Category.HOUSEHOLD, new BigDecimal("20.00"), today));

        mvc.perform(get("/api/v1/report/monthly")
                        .param("month", YearMonth.now().toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.month").value(YearMonth.now().toString()))
                .andExpect(jsonPath("$.data.archived").value(false))
                .andExpect(jsonPath("$.data.foodCost").value("30.00"))
                .andExpect(jsonPath("$.data.nonFoodCost").value("20.00"))
                .andExpect(jsonPath("$.data.totalCost").value("50.00"))
                .andExpect(jsonPath("$.data.wasteCost").value("3.00"))
                .andExpect(jsonPath("$.data.costWasteRate").value("0.1000"))
                .andExpect(jsonPath("$.data.utilRate").value("0.8000"))
                .andExpect(jsonPath("$.data.timelyRate").value("0.8000"))
                .andExpect(jsonPath("$.data.score").value("80.0"))
                .andExpect(jsonPath("$.data.categories.length()").value(1))
                .andExpect(jsonPath("$.data.categories[0].category").value("VEGETABLE"))
                .andExpect(jsonPath("$.data.categories[0].purchaseAmount").value("30.00"))
                .andExpect(jsonPath("$.data.categories[0].wasteAmount").value("3.00"))
                .andExpect(jsonPath("$.data.categories[0].portionWasteRate").value("0.2000"))
                .andExpect(jsonPath("$.data.categories[0].overThreshold").value(false))
                .andExpect(jsonPath("$.data.advices.length()").value(0));

        mvc.perform(get("/api/v1/report/monthly/{month}/categories/{category}",
                        YearMonth.now().toString(), "VEGETABLE")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.purchaseAmount").value("30.00"))
                .andExpect(jsonPath("$.data.wasteAmount").value("3.00"))
                .andExpect(jsonPath("$.data.topWasted[0].name").value("番茄"))
                .andExpect(jsonPath("$.data.topWasted[0].count").value(1));
    }

    @Test
    void archiveFreezesSnapshotAndGeneratesNextMonthAdvice() throws Exception {
        String username = uniqueName("rptarch");
        String token = registerUser(username);
        long userId = userIdOf(username);
        Actor actor = new Actor(userId, Role.USER, "test");
        YearMonth previous = YearMonth.now().minusMonths(1);

        FoodView food = inventoryService.addManual(actor, food("番茄", "1000", "60.00",
                previous.atDay(10), previous.atDay(13)));
        inventoryService.consume(actor, consume(food.getFoodId(), "100", "rpt-arch-consume"));
        inventoryService.discard(actor, discard(food.getFoodId(), "400", "rpt-arch-discard"));
        jdbc.update("UPDATE consumption_log SET occurred_at = ? WHERE food_id = ?",
                previous.atDay(11).atTime(10, 0), food.getFoodId());

        reportService.archive(userId, previous);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM monthly_report "
                + "WHERE user_id = ? AND report_month = ?", Long.class, userId, previous.toString())).isEqualTo(1);

        mvc.perform(get("/api/v1/report/monthly")
                        .param("month", previous.toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.archived").value(true))
                .andExpect(jsonPath("$.data.archivedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.foodCost").value("60.00"))
                .andExpect(jsonPath("$.data.wasteCost").value("24.00"))
                .andExpect(jsonPath("$.data.costWasteRate").value("0.4000"))
                .andExpect(jsonPath("$.data.utilRate").value("0.2000"))
                .andExpect(jsonPath("$.data.timelyRate").value("0.2000"))
                .andExpect(jsonPath("$.data.score").value("20.0"))
                .andExpect(jsonPath("$.data.categories[0].overThreshold").value(true))
                .andExpect(jsonPath("$.data.notes[0]").value("归档后的补录未计入"));

        mvc.perform(get("/api/v1/report/monthly")
                        .param("month", YearMonth.now().toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.advices.length()").value(1))
                .andExpect(jsonPath("$.data.advices[0].category").value("VEGETABLE"))
                .andExpect(jsonPath("$.data.advices[0].factor").value("0.80"))
                .andExpect(jsonPath("$.data.advices[0].status").value("SUGGESTED"))
                .andExpect(jsonPath("$.data.advices[0].defaultChecked").value(false));

        Long adviceId = jdbc.queryForObject("SELECT id FROM reduce_advice WHERE user_id = ? "
                + "AND applicable_month = ? AND category = 'VEGETABLE'", Long.class, userId,
                YearMonth.now().toString());
        mvc.perform(put("/api/v1/report/advices/{adviceId}", adviceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of("status", "APPLIED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPLIED"));

        mvc.perform(get("/api/v1/report/monthly")
                        .param("month", YearMonth.now().toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.advices[0].status").value("APPLIED"))
                .andExpect(jsonPath("$.data.advices[0].defaultChecked").value(true));

        mvc.perform(get("/api/v1/report/months")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].month").value(YearMonth.now().toString()))
                .andExpect(jsonPath("$.data[0].archived").value(false))
                .andExpect(jsonPath("$.data[1].month").value(previous.toString()))
                .andExpect(jsonPath("$.data[1].archived").value(true));

        jdbc.update("INSERT INTO reduce_advice (user_id, applicable_month, category, factor, status) "
                + "VALUES (?, ?, 'MEAT', 0.80, 'SUGGESTED')", userId, previous.toString());
        Long expiredId = jdbc.queryForObject("SELECT id FROM reduce_advice WHERE user_id = ? "
                + "AND applicable_month = ? AND category = 'MEAT'", Long.class, userId, previous.toString());
        mvc.perform(put("/api/v1/report/advices/{adviceId}", expiredId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of("status", "IGNORED"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(51001));
    }

    @Test
    void archiveAllRunsPerActiveUserAndIsIdempotent() throws Exception {
        String username = uniqueName("rptjob");
        String token = registerUser(username);
        long userId = userIdOf(username);
        YearMonth month = YearMonth.of(2026, 9);
        ledgerService.record(new ExpenseCommand(userId, null, userId * 1000 + 2,
                ItemType.FOOD, Category.VEGETABLE, new BigDecimal("12.00"), month.atDay(5)));

        reportService.archiveAll(month);
        reportService.archiveAll(month);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM monthly_report "
                + "WHERE user_id = ? AND report_month = ?", Long.class, userId, month.toString())).isEqualTo(1);

        mvc.perform(get("/api/v1/report/monthly")
                        .param("month", month.toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.archived").value(true))
                .andExpect(jsonPath("$.data.totalCost").value("12.00"));
    }

    @Test
    void archiveIncludesUsersWithOnlyDiscards() throws Exception {
        String username = uniqueName("rptflow");
        registerUser(username);
        long userId = userIdOf(username);
        Actor actor = new Actor(userId, Role.USER, "test");
        YearMonth month = YearMonth.now().minusMonths(5);
        for (int i = 0; i < 3; i++) {
            FoodView item = inventoryService.addManual(actor, food("番茄", "100", "10",
                    month.minusMonths(1).atDay(20), month.atDay(1)));
            inventoryService.discard(actor, discard(item.getFoodId(), "100", "flow-" + i));
            jdbc.update("UPDATE consumption_log SET occurred_at = ? WHERE food_id = ?",
                    month.atDay(2).atStartOfDay(), item.getFoodId());
        }

        reportService.archiveAll(month);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM monthly_report WHERE user_id = ? "
                + "AND report_month = ? AND waste_cost = 30 AND cost_waste_rate IS NULL",
                Integer.class, userId, month.toString())).isOne();
        assertThat(reportService.advice(userId, month.plusMonths(1))).hasSize(1);
    }

    @Test
    void archiveKeepsCrossMonthWasteRateOfTen() throws Exception {
        String username = uniqueName("rptrate");
        registerUser(username);
        long userId = userIdOf(username);
        Actor actor = new Actor(userId, Role.USER, "test");
        YearMonth month = YearMonth.now().minusMonths(2);
        FoodView item = inventoryService.addManual(actor, food("番茄", "100", "10",
                month.minusMonths(1).atDay(20), month.atDay(1)));
        inventoryService.discard(actor, discard(item.getFoodId(), "100", "rate"));
        jdbc.update("UPDATE consumption_log SET occurred_at = ? WHERE food_id = ?",
                month.atDay(2).atStartOfDay(), item.getFoodId());
        inventoryService.addManual(actor, food("番茄", "100", "1", month.atDay(2), month.atDay(5)));

        reportService.archive(userId, month);
        assertThat(reportService.query(actor, month).getCostWasteRate()).isEqualByComparingTo("10.0000");
    }

    @Test
    void isolatesAdviceOwnership() throws Exception {
        String owner = uniqueName("rptown");
        registerUser(owner);
        long ownerId = userIdOf(owner);
        String otherToken = registerUser(uniqueName("rptother"));

        jdbc.update("INSERT INTO reduce_advice (user_id, applicable_month, category, factor, status) "
                + "VALUES (?, ?, 'FRUIT', 0.80, 'SUGGESTED')", ownerId, YearMonth.now().toString());
        Long adviceId = jdbc.queryForObject("SELECT id FROM reduce_advice WHERE user_id = ?",
                Long.class, ownerId);

        mvc.perform(put("/api/v1/report/advices/{adviceId}", adviceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(otherToken))
                        .content(json.writeValueAsString(Map.of("status", "APPLIED"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }

    @Test
    void validatesParametersAndAuth() throws Exception {
        String token = registerUser(uniqueName("rptval"));
        String admin = adminToken(Role.SYSTEM_ADMIN);

        mvc.perform(get("/api/v1/report/monthly"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/report/monthly").param("month", "2026-12")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
        mvc.perform(get("/api/v1/report/monthly")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/report/monthly").param("month", "2026/12")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/report/monthly/{month}/categories/{category}", "2026-12", "FOO")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/report/monthly/{month}/categories/{category}", "2026-12", "HOUSEHOLD")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(put("/api/v1/report/advices/{adviceId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(token))
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
    }

    @Test
    void archivedMissingCategoryIgnoresLatePrice() throws Exception {
        String username = uniqueName("revarch");
        String token = registerUser(username);
        long userId = userIdOf(username);
        Actor actor = new Actor(userId, Role.USER, "test");
        YearMonth month = YearMonth.now().minusMonths(3);
        FoodView food = inventoryService.addManual(actor, food("番茄", "200", "0.00",
                month.atDay(1), month.atDay(9)));
        ledgerService.record(new ExpenseCommand(userId, null, userId * 1000 + 50,
                ItemType.FOOD, Category.MEAT, new BigDecimal("12.00"), month.atDay(2)));
        reportService.archive(userId, month);
        String url = "/api/v1/report/monthly/" + month + "/categories/VEGETABLE";
        mvc.perform(get(url).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.purchaseAmount").value("0.00"));

        mvc.perform(put("/api/v1/inventory/foods/" + food.getFoodId())
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of("price", "8.00"))))
                .andExpect(status().isOk());
        assertThat(reportService.query(actor, month).getFoodCost()).isEqualByComparingTo("12.00");
        mvc.perform(get(url).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.purchaseAmount").value("0.00"))
                .andExpect(jsonPath("$.data.wasteAmount").value("0.00"))
                .andExpect(jsonPath("$.data.portionWasteRate").doesNotExist())
                .andExpect(jsonPath("$.data.topWasted").isEmpty());
    }

    private static FoodCommand food(String name, String quantity, String price,
                                    LocalDate purchaseDate, LocalDate expireDate) {
        FoodCommand cmd = new FoodCommand();
        cmd.setName(name);
        cmd.setCategory(Category.VEGETABLE);
        cmd.setQuantity(new BigDecimal(quantity));
        cmd.setUnit(Unit.G);
        cmd.setPrice(new BigDecimal(price));
        cmd.setStorageZone(StorageZone.FRIDGE);
        cmd.setPurchaseDate(purchaseDate);
        cmd.setExpireDate(expireDate);
        return cmd;
    }

    private static ConsumeCommand consume(Long foodId, String quantity, String operationId) {
        ConsumeCommand cmd = new ConsumeCommand();
        cmd.setFoodId(foodId);
        cmd.setQuantity(new BigDecimal(quantity));
        cmd.setUnit(Unit.G);
        cmd.setOperationId(operationId);
        return cmd;
    }

    private static DiscardCommand discard(Long foodId, String quantity, String operationId) {
        DiscardCommand cmd = new DiscardCommand();
        cmd.setFoodId(foodId);
        cmd.setQuantity(new BigDecimal(quantity));
        cmd.setUnit(Unit.G);
        cmd.setOperationId(operationId);
        return cmd;
    }

    private long userIdOf(String username) {
        return jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?",
                Long.class, username);
    }
}
