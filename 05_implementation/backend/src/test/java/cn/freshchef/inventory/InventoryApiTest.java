package cn.freshchef.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.inventory.api.BatchProgress;
import cn.freshchef.inventory.api.ConfirmedFood;
import cn.freshchef.inventory.api.DeductionPlan;
import cn.freshchef.inventory.api.FlowAggregate;
import cn.freshchef.inventory.api.FlowView;
import cn.freshchef.inventory.api.FoodSnapshot;
import cn.freshchef.inventory.api.FoodView;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.ledger.api.ExpenseAggregate;
import cn.freshchef.ledger.api.LedgerService;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** API-INV-01～09 及跨模块接口（acceptConfirmed、consumePlan、transitBatch、listAvailable、aggregateFlows）。 */
class InventoryApiTest extends WebTestBase {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private Clock clock;

    @Test
    void manualAddEnforcesQuantityAndPriceLimits() throws Exception {
        String token = registerUser(uniqueName("invlimit"));
        LocalDate today = LocalDate.now(clock);
        for (String field : List.of("price", "quantity")) {
            Map<String, String> body = new HashMap<>(Map.of(
                    "name", "番茄", "category", "VEGETABLE", "quantity", "1", "unit", "g",
                    "storageZone", "FRIDGE", "purchaseDate", today.toString(),
                    "expireDate", today.plusDays(1).toString()));
            body.put(field, "99999");
            postJson("/api/v1/inventory/foods", body, token).andExpect(status().isOk());
            body.put(field, "100000");
            postJson("/api/v1/inventory/foods", body, token).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(10001));
        }
    }

    @Test
    void estimateComparesConsumptionWithRemainingShelfLife() throws Exception {
        String token = registerUser(uniqueName("invmilk"));
        LocalDate today = LocalDate.now(clock);
        // 两人按字典基准每天共喝 500 ml，3 L 预计喝 6 天。剩余 6 天时恰好喝完。
        for (int age : List.of(0, 1, 3, 7, 8)) {
            mvc.perform(get("/api/v1/inventory/foods/estimate").header("Authorization", bearer(token))
                            .param("name", "牛奶").param("quantity", "3000").param("unit", "ml")
                            .param("purchaseDate", today.minusDays(age).toString()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.estimatedDays").value(6))
                    .andExpect(jsonPath("$.data.suggestedExpireDate").value(today.plusDays(7 - age).toString()))
                    .andExpect(jsonPath("$.data.overstock").value(age > 1));
        }
    }

    @Test
    void estimateUsesSelectedExpiryWithoutChangingTheDictionarySuggestion() throws Exception {
        String token = registerUser(uniqueName("invdate"));
        LocalDate today = LocalDate.now(clock);
        mvc.perform(get("/api/v1/inventory/foods/estimate").header("Authorization", bearer(token))
                        .param("name", "牛奶").param("quantity", "3000").param("unit", "ml")
                        .param("expireDate", today.plusDays(4).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.overstock").value(true))
                .andExpect(jsonPath("$.data.suggestedExpireDate").value(today.plusDays(7).toString()));
        mvc.perform(get("/api/v1/inventory/foods/estimate").header("Authorization", bearer(token))
                        .param("name", "牛奶").param("purchaseDate", today.toString())
                        .param("expireDate", today.toString()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));
    }

    @Test
    void estimateWithoutShelfLifeWaitsForSelectedExpiry() throws Exception {
        String token = registerUser(uniqueName("invfreezer"));
        LocalDate today = LocalDate.now(clock);
        String path = "/api/v1/inventory/foods/estimate";
        mvc.perform(get(path).header("Authorization", bearer(token))
                        .param("name", "牛奶").param("storageZone", "FREEZER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.overstock").value(false))
                .andExpect(jsonPath("$.data.suggestedExpireDate").doesNotExist())
                .andExpect(jsonPath("$.data.hint").value(containsString("手动填写")));
        mvc.perform(get(path).header("Authorization", bearer(token))
                        .param("name", "牛奶").param("storageZone", "FREEZER")
                        .param("quantity", "3").param("unit", "L").param("expireDate", today.plusDays(4).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.estimatedDays").value(6))
                .andExpect(jsonPath("$.data.overstock").value(true));
        mvc.perform(get(path).header("Authorization", bearer(token))
                        .param("name", "牛奶").param("purchaseDate", today.plusDays(1).toString()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));
    }

    @Test
    void manualAddListOverviewEstimateAndUpdateWithLedgerSync() throws Exception {
        String user = uniqueName("invmain");
        String token = registerUser(user);
        long userId = userIdOf(user);
        LocalDate today = LocalDate.now(clock);

        // API-INV-03 入库预估（命中 seed.sql 中的“番茄”）
        mvc.perform(get("/api/v1/inventory/foods/estimate")
                        .param("name", "番茄")
                        .param("quantity", "2000")
                        .param("unit", "g")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dictId").isNumber())
                .andExpect(jsonPath("$.data.category").value("VEGETABLE"))
                .andExpect(jsonPath("$.data.storageZone").value("FRIDGE"))
                .andExpect(jsonPath("$.data.suggestedExpireDate").isNotEmpty())
                .andExpect(jsonPath("$.data.estimatedDays").isNumber());

        // API-INV-04 手动入库：1 斤 -> 自动归一化 500.00 g，同步记食品账
        JsonNode created = data(postJson("/api/v1/inventory/foods", Map.of(
                "name", "番茄",
                "category", "VEGETABLE",
                "quantity", "1",
                "unit", "斤",
                "price", "12.50",
                "storageZone", "FRIDGE",
                "purchaseDate", today.minusDays(1).toString(),
                "expireDate", today.plusDays(1).toString()
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("URGENT"))
                .andExpect(jsonPath("$.data.expenseId").isNumber()));
        long tomatoId = created.get("foodId").asLong();

        // 0 元入库不记账，后续改价补建食品账（U23）
        JsonNode zeroPrice = data(postJson("/api/v1/inventory/foods", Map.of(
                "name", "生抽",
                "category", "SEASONING",
                "quantity", "1",
                "unit", "L",
                "storageZone", "AMBIENT",
                "purchaseDate", today.minusDays(2).toString(),
                "expireDate", today.plusDays(90).toString()
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expenseId").doesNotExist()));
        long soyId = zeroPrice.get("foodId").asLong();

        // 模拟生抽超过 14 天未核对
        jdbc.update("UPDATE food_item SET updated_at = ? WHERE food_id = ?",
                LocalDateTime.now(clock).minusDays(20), soyId);

        // API-INV-02 库存概览
        mvc.perform(get("/api/v1/inventory/overview").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(2))
                .andExpect(jsonPath("$.data.fridgeCount").value(1))
                .andExpect(jsonPath("$.data.ambientCount").value(1))
                .andExpect(jsonPath("$.data.urgentCount").value(1))
                .andExpect(jsonPath("$.data.staleSeasoningCount").value(1));

        // API-INV-01 库存列表：紧急度排序（URGENT 排在 NORMAL 前），质量已归一化为 g
        mvc.perform(get("/api/v1/inventory/foods").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list[0].foodId").value(tomatoId))
                .andExpect(jsonPath("$.data.list[0].quantity").value("500.00"))
                .andExpect(jsonPath("$.data.list[0].unit").value("g"))
                .andExpect(jsonPath("$.data.list[1].foodId").value(soyId))
                .andExpect(jsonPath("$.data.list[1].quantity").value("1000.00"))
                .andExpect(jsonPath("$.data.list[1].unit").value("ml"));

        // API-INV-05 补录金额并改过期日重算状态
        mvc.perform(put("/api/v1/inventory/foods/" + soyId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "price", "19.90",
                                "expireDate", today.plusDays(2).toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value("19.90"))
                .andExpect(jsonPath("$.data.status").value("NEAR"));

        ExpenseAggregate agg = ledgerService.aggregate(userId, YearMonth.from(today.minusDays(2)));
        assertThat(agg.foodCost()).isGreaterThanOrEqualTo(new BigDecimal("19.90"));
    }

    @Test
    void consumeDiscardSeasoningLevelAndRevokeFlow() throws Exception {
        String user = uniqueName("invflow");
        String token = registerUser(user);
        LocalDate today = LocalDate.now(clock);

        long beefId = data(postJson("/api/v1/inventory/foods", Map.of(
                "name", "牛肉",
                "category", "MEAT",
                "quantity", "1",
                "unit", "kg",
                "price", "60.00",
                "storageZone", "FRIDGE",
                "purchaseDate", today.minusDays(2).toString(),
                "expireDate", today.plusDays(3).toString()
        ), token)).get("foodId").asLong();

        // API-INV-06 跨单位换算扣减（0.5 斤 = 250g）
        JsonNode c1 = data(postJson("/api/v1/inventory/foods/" + beefId + "/consume", Map.of(
                "operationId", "op-beef-1",
                "quantity", "0.5",
                "unit", "斤"
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingQuantity").value("750.00"))
                .andExpect(jsonPath("$.data.status").value("NEAR")));
        long log1 = c1.get("logId").asLong();

        // 相同 operationId 幂等重放不重复扣减
        postJson("/api/v1/inventory/foods/" + beefId + "/consume", Map.of(
                "operationId", "op-beef-1",
                "quantity", "0.5",
                "unit", "斤"
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logId").value(log1))
                .andExpect(jsonPath("$.data.remainingQuantity").value("750.00"));

        // 单位不可换算 -> 30003
        postJson("/api/v1/inventory/foods/" + beefId + "/consume", Map.of(
                "operationId", "op-beef-badunit",
                "quantity", "1",
                "unit", "个"
        ), token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(30003));

        // 超出余量 -> 30002
        postJson("/api/v1/inventory/foods/" + beefId + "/consume", Map.of(
                "operationId", "op-beef-over",
                "quantity", "800",
                "unit", "g"
        ), token).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30002));

        // API-INV-07 丢弃全部余量（750g -> 0，状态 DISCARDED，浪费金额 45.00）
        JsonNode d1 = data(postJson("/api/v1/inventory/foods/" + beefId + "/discard", Map.of(
                "operationId", "op-beef-discard"
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingQuantity").value("0.00"))
                .andExpect(jsonPath("$.data.wasteAmount").value("45.00"))
                .andExpect(jsonPath("$.data.status").value("DISCARDED")));
        long discardLogId = d1.get("logId").asLong();

        // 终态食材不能再修改 -> 30001
        mvc.perform(put("/api/v1/inventory/foods/" + beefId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"牛腩\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30001));

        // 非最近一条流水不可撤销 -> 30004
        mvc.perform(post("/api/v1/inventory/logs/" + log1 + "/revoke")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(30004));

        // API-INV-09 撤销最近一条当日流水 -> 恢复余量 750.00 与状态 NEAR
        mvc.perform(post("/api/v1/inventory/logs/" + discardLogId + "/revoke")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.foodId").value(beefId))
                .andExpect(jsonPath("$.data.remainingQuantity").value("750.00"))
                .andExpect(jsonPath("$.data.status").value("NEAR"));

        // API-INV-08 调料四档余量更新
        long saltId = data(postJson("/api/v1/inventory/foods", Map.of(
                "name", "盐",
                "category", "SEASONING",
                "quantity", "500",
                "unit", "g",
                "storageZone", "AMBIENT",
                "purchaseDate", today.toString(),
                "expireDate", today.plusDays(180).toString()
        ), token)).get("foodId").asLong();

        mvc.perform(put("/api/v1/inventory/foods/" + saltId + "/remaining-level")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"operationId\":\"op-salt-half\",\"level\":\"HALF\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logId").isNumber())
                .andExpect(jsonPath("$.data.remainingQuantity").value("250.00"))
                .andExpect(jsonPath("$.data.status").value("NORMAL"));

        mvc.perform(put("/api/v1/inventory/foods/" + saltId + "/remaining-level")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"operationId\":\"op-salt-empty\",\"level\":\"EMPTY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingQuantity").value("0.00"))
                .andExpect(jsonPath("$.data.status").value("CONSUMED"));
    }

    @Test
    void crossModuleContractsAcceptConfirmedConsumePlanTransitAndAggregate() throws Exception {
        String user = uniqueName("invx");
        registerUser(user);
        long userId = userIdOf(user);
        Actor actor = new Actor(userId, Role.USER, "t-invx");
        LocalDate today = LocalDate.now(clock);

        // 1. acceptConfirmed 幂等入库 + 双轨记账
        FoodView f1 = inventoryService.acceptConfirmed(new ConfirmedFood(
                userId, 9001L, 1L, "番茄", Category.VEGETABLE, StorageZone.FRIDGE,
                new BigDecimal("400"), Unit.G, new BigDecimal("8.00"),
                today.minusDays(1), today.plusDays(2)));
        FoodView f1Dup = inventoryService.acceptConfirmed(new ConfirmedFood(
                userId, 9001L, 1L, "番茄", Category.VEGETABLE, StorageZone.FRIDGE,
                new BigDecimal("400"), Unit.G, new BigDecimal("8.00"),
                today.minusDays(1), today.plusDays(2)));
        assertThat(f1Dup.getFoodId()).isEqualTo(f1.getFoodId());
        assertThat(f1Dup.getExpenseId()).isEqualTo(f1.getExpenseId());

        FoodView f2 = inventoryService.acceptConfirmed(new ConfirmedFood(
                userId, 9002L, 2L, "鸡蛋", Category.EGG_DAIRY, StorageZone.FRIDGE,
                new BigDecimal("6"), Unit.PIECE, new BigDecimal("9.00"),
                today.minusDays(1), today.plusDays(10)));

        // 2. consumePlan 任一批不足整批回滚（40002）
        DeductionPlan badPlan = new DeductionPlan();
        badPlan.setOperationId("plan-fail-1");
        badPlan.setLines(List.of(
                DeductionPlan.Line.forConsume(f1.getFoodId(), new BigDecimal("100"), Unit.G),
                DeductionPlan.Line.forConsume(f2.getFoodId(), new BigDecimal("10"), Unit.PIECE)));
        assertThatThrownBy(() -> inventoryService.consumePlan(actor, badPlan))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getErrorCode())
                .isEqualTo(ErrorCode.STOCK_CHANGED);

        // 验证 f1 未被扣减（回滚成功）
        List<FoodSnapshot> snapsAfterRollback = inventoryService.listAvailable(userId);
        assertThat(snapsAfterRollback).filteredOn(s -> s.foodId().equals(f1.getFoodId()))
                .first().extracting(FoodSnapshot::quantity).isEqualTo(new BigDecimal("400.00"));

        // 3. consumePlan 正常多批扣减（连续两次消耗，验证 dictRates 历史耗速样本 >= 2）
        DeductionPlan okPlan1 = new DeductionPlan();
        okPlan1.setOperationId("plan-ok-1");
        okPlan1.setLines(List.of(
                DeductionPlan.Line.forConsume(f1.getFoodId(), new BigDecimal("200"), Unit.G),
                DeductionPlan.Line.forConsume(f2.getFoodId(), new BigDecimal("2"), Unit.PIECE)));
        List<FlowView> flows1 = inventoryService.consumePlan(actor, okPlan1);
        assertThat(flows1).hasSize(2);

        DeductionPlan okPlan2 = new DeductionPlan();
        okPlan2.setOperationId("plan-ok-2");
        okPlan2.setLines(List.of(DeductionPlan.Line.forConsume(f1.getFoodId(), new BigDecimal("200"), Unit.G)));
        List<FlowView> flows2 = inventoryService.consumePlan(actor, okPlan2);
        assertThat(flows2.get(0).getStatus()).isEqualTo(FoodStatus.CONSUMED);

        // 4. transitBatch 迁移到未来日期使 f2 过期，验证 status = OVERDUE 且 overdueDays > 0
        BatchProgress progress = inventoryService.transitBatch(today.plusDays(12));
        assertThat(progress.fridgeUpdated()).isGreaterThanOrEqualTo(1);
        List<FoodSnapshot> afterTransit = inventoryService.listAvailable(userId);
        assertThat(afterTransit).hasSize(1);
        assertThat(afterTransit.get(0).foodId()).isEqualTo(f2.getFoodId());
        assertThat(afterTransit.get(0).status()).isEqualTo(FoodStatus.OVERDUE);
        assertThat(afterTransit.get(0).overdueDays()).isEqualTo(2);

        // 5. aggregateFlows 汇总当月份数、临期挽救与单品耗速
        FlowAggregate agg = inventoryService.aggregateFlows(userId, YearMonth.from(today));
        assertThat(agg.consumedPortions()).isEqualByComparingTo("1.3333");
        assertThat(agg.urgentQueuePortions()).isEqualByComparingTo("1.0000");
        assertThat(agg.savedUrgentPortions()).isEqualByComparingTo("1.0000");
        assertThat(agg.dictRates().get(1L).sampleCount()).isEqualTo(2);
        assertThat(agg.dictRates().get(1L).dailyRatePerPerson()).isNotNull();
    }

    @Test
    void inventoryAuthIsolationAndValidation() throws Exception {
        String tokenA = registerUser(uniqueName("inva"));
        String tokenB = registerUser(uniqueName("invb"));
        LocalDate today = LocalDate.now(clock);

        // 未登录 401，管理员 403
        mvc.perform(get("/api/v1/inventory/foods")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/inventory/overview")
                        .header("Authorization", bearer(adminToken(Role.CONTENT_ADMIN))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));

        // 参数错误（过期日早于购买日、品类为 HOUSEHOLD、非法 status）-> 10001
        postJson("/api/v1/inventory/foods", Map.of(
                "name", "苹果",
                "category", "FRUIT",
                "quantity", "3",
                "unit", "个",
                "storageZone", "FRIDGE",
                "purchaseDate", today.toString(),
                "expireDate", today.toString()
        ), tokenA).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));

        postJson("/api/v1/inventory/foods", Map.of(
                "name", "纸巾",
                "category", "HOUSEHOLD",
                "quantity", "1",
                "unit", "包",
                "storageZone", "AMBIENT",
                "purchaseDate", today.toString(),
                "expireDate", today.plusDays(10).toString()
        ), tokenA).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));

        mvc.perform(get("/api/v1/inventory/foods").param("status", "UNKNOWN")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));

        // 越权操作他人食材 -> 统一返回 404 / 10002
        long foodA = data(postJson("/api/v1/inventory/foods", Map.of(
                "name", "牛奶",
                "category", "EGG_DAIRY",
                "quantity", "500",
                "unit", "ml",
                "storageZone", "FRIDGE",
                "purchaseDate", today.toString(),
                "expireDate", today.plusDays(5).toString()
        ), tokenA)).get("foodId").asLong();

        postJson("/api/v1/inventory/foods/" + foodA + "/consume", Map.of(
                "operationId", "op-steal",
                "quantity", "100",
                "unit", "ml"
        ), tokenB).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(10002));
    }

    private long userIdOf(String username) {
        return jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, username);
    }
}
