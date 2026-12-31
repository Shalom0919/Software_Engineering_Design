package cn.freshchef.shopping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.DomainEventPublisher;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.event.BatchConfirmed;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** 采购清单 I1 接口与预录入确认联动测试。 */
class ShoppingApiTest extends WebTestBase {

    @Autowired
    private DomainEventPublisher eventPublisher;

    @Autowired
    private Clock clock;

    private ResultActions putJson(String path, Object body, String token) throws Exception {
        return mvc.perform(put(path).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    // ---------- 权限校验 ----------

    @Test
    void shoppingEndpointsRequireUserRole() throws Exception {
        postJson("/api/v1/shopping/items", Map.of("ingredientName", "鸡蛋"), null)
                .andExpect(status().isUnauthorized());
        String admin = adminToken(Role.CONTENT_ADMIN);
        postJson("/api/v1/shopping/items", Map.of("ingredientName", "鸡蛋"), admin)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
    }

    @Test
    void listUsesCurrentHouseholdRecipeContributionsAndMonthlyAdvice() throws Exception {
        String name = uniqueName("shop_list");
        String token = registerUser(name);
        String title = uniqueName("番茄汤");
        long recipeId = createPublishedRecipe(adminToken(Role.CONTENT_ADMIN), title, List.of(
                Map.of("name", "番茄", "quantity", "2", "unit", "kg", "mainIngredient", true)));
        postJson("/api/v1/shopping/items/from-recipes", Map.of("recipes", List.of(Map.of("recipeId", recipeId))), token)
                .andExpect(status().isOk());
        postJson("/api/v1/shopping/items", Map.of("ingredientName", "未收录食材"), token).andExpect(status().isOk());
        String month = java.time.YearMonth.now(clock).toString();
        jdbc.update("INSERT INTO reduce_advice (user_id, applicable_month, category, factor, status) "
                + "SELECT user_id, ?, 'VEGETABLE', 0.80, 'APPLIED' FROM user_account WHERE username = ?", month, name);
        mvc.perform(get("/api/v1/shopping/items").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.householdSize").value(2))
                .andExpect(jsonPath("$.data.adviceMonth").value(month))
                .andExpect(jsonPath("$.data.items[0].recipes[0].title").value(title))
                .andExpect(jsonPath("$.data.items[0].recipes[0].contributionQuantity").value("2.00"))
                .andExpect(jsonPath("$.data.items[0].estimatedDays").value(10))
                .andExpect(jsonPath("$.data.items[0].shelfDays").value(7))
                .andExpect(jsonPath("$.data.items[0].overstock").value(true))
                .andExpect(jsonPath("$.data.items[0].advice.defaultChecked").value(true))
                .andExpect(jsonPath("$.data.items[1].shelfHint").value("缺少保质期参考"))
                .andExpect(jsonPath("$.data.items[1].overstock").value(false));
        mvc.perform(patch("/api/v1/profile/household-size").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"householdSize\":4}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/shopping/items").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.items[0].estimatedDays").value(5))
                .andExpect(jsonPath("$.data.items[0].overstock").value(false));
    }

    @Test
    void transferLinksOneBatchAndStocksOnlyAfterConfirmation() throws Exception {
        String token = registerUser(uniqueName("shop_batch"));
        long id = data(postJson("/api/v1/shopping/items",
                Map.of("ingredientName", "鸡蛋", "quantity", "6", "unit", "个"), token)).get("itemId").asLong();
        String transfer = "/api/v1/shopping/transfer";
        var request = Map.of("itemIds", List.of(id));
        postJson(transfer, request, token).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(41002));
        postJson("/api/v1/shopping/items/sync-checked", Map.of("changes", List.of(
                Map.of("itemId", id, "checked", true))), token).andExpect(status().isOk());
        long batchId = data(postJson(transfer, request, token).andExpect(status().isOk())).get("batchId").asLong();
        postJson(transfer, request, token).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(41002));
        mvc.perform(get("/api/v1/shopping/items").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.items[0].buyStatus").value("BOUGHT"));
        String batch = "/api/v1/preentry/batches/" + batchId;
        mvc.perform(get(batch).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.source").value("SHOPPING_LIST"))
                .andExpect(jsonPath("$.data.purchaseDate").value(LocalDate.now(clock).toString()))
                .andExpect(jsonPath("$.data.items[0].rawName").value("鸡蛋"))
                .andExpect(jsonPath("$.data.items[0].quantity").value("6.00"));
        postJson(batch + "/confirm", Map.of(), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.foodCount").value(1));
        mvc.perform(get("/api/v1/shopping/items").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.items").isEmpty());
        mvc.perform(get("/api/v1/shopping/items?includeStocked=true").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.items[0].buyStatus").value("STOCKED"));
    }

    @Test
    void droppedItemCanTransferAgainAfterBatchConfirmation() throws Exception {
        String token = registerUser(uniqueName("revshop"));
        String items = "/api/v1/shopping/items";
        long first = data(postJson(items, Map.of("ingredientName", "鸡蛋", "quantity", "6",
                "unit", "个"), token)).get("itemId").asLong();
        long second = data(postJson(items, Map.of("ingredientName", "番茄", "quantity", "100",
                "unit", "g"), token)).get("itemId").asLong();
        postJson(items + "/sync-checked", Map.of("changes", List.of(
                Map.of("itemId", first, "checked", true), Map.of("itemId", second, "checked", true))),
                token).andExpect(status().isOk());
        String transfer = "/api/v1/shopping/transfer";
        long batch = data(postJson(transfer, Map.of("itemIds", List.of(first, second)), token))
                .get("batchId").asLong();
        String route = "/api/v1/preentry/batches/" + batch;
        JsonNode entry = data(mvc.perform(get(route).header("Authorization", bearer(token))))
                .get("items").get(0);
        assertThat(entry.get("rawName").asText()).isEqualTo("鸡蛋");
        mvc.perform(delete(route + "/items/" + entry.get("preId").asLong())
                        .header("Authorization", bearer(token))).andExpect(status().isOk());
        postJson(route + "/confirm", Map.of(), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.foodCount").value(1));

        mvc.perform(get(items).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.items[0].itemId").value(first))
                .andExpect(jsonPath("$.data.items[0].buyStatus").value("BOUGHT"));
        postJson(transfer, Map.of("itemIds", List.of(first)), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchId").isNumber());
        postJson(transfer, Map.of("itemIds", List.of(second)), token).andExpect(status().isConflict());
    }

    @Test
    void droppingEveryEntryAllowsSameSelectionInNewBatch() throws Exception {
        String name = uniqueName("shopdrop");
        String token = registerUser(name);
        long userId = jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, name);
        long itemId = data(postJson("/api/v1/shopping/items", Map.of("ingredientName", "鸡蛋",
                "quantity", "6", "unit", "个"), token)).get("itemId").asLong();
        postJson("/api/v1/shopping/items/sync-checked", Map.of("changes", List.of(
                Map.of("itemId", itemId, "checked", true))), token).andExpect(status().isOk());
        String transfer = "/api/v1/shopping/transfer";
        var request = Map.of("itemIds", List.of(itemId));
        long oldId = data(postJson(transfer, request, token)).get("batchId").asLong();
        String route = "/api/v1/preentry/batches/" + oldId;
        long preId = data(mvc.perform(get(route).header("Authorization", bearer(token))))
                .get("items").get(0).get("preId").asLong();
        mvc.perform(delete(route + "/items/" + preId).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        postJson(route + "/confirm", Map.of(), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.foodCount").value(0));

        long newId = data(postJson(transfer, request, token).andExpect(status().isOk())).get("batchId").asLong();
        assertThat(newId).isNotEqualTo(oldId);
        eventPublisher.publish(new BatchConfirmed(oldId, userId, List.of()));
        postJson(transfer, request, token).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(41002));
        postJson("/api/v1/preentry/batches/" + newId + "/confirm", Map.of(), token)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.foodCount").value(1));
    }

    @Test
    void listAndTransferValidateInputAndIsolateUsers() throws Exception {
        String owner = registerUser(uniqueName("shop_owner"));
        String other = registerUser(uniqueName("shop_other"));
        long id = data(postJson("/api/v1/shopping/items", Map.of("ingredientName", "牛奶"), owner)).get("itemId").asLong();
        String items = "/api/v1/shopping/items";
        String transfer = "/api/v1/shopping/transfer";
        mvc.perform(get(items)).andExpect(status().isUnauthorized());
        mvc.perform(get(items).header("Authorization", bearer(other))).andExpect(jsonPath("$.data.items").isEmpty());
        mvc.perform(get(items).param("includeStocked", "invalid").header("Authorization", bearer(owner)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));
        postJson(transfer, Map.of("itemIds", List.of(id)), null).andExpect(status().isUnauthorized());
        postJson(transfer, Map.of("itemIds", List.of()), owner).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        postJson(transfer, Map.of("itemIds", List.of(id)), other).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }

    // ---------- API-SHOP-02、05、07 手动添加/单位换算合并/修改/删除/越权 ----------

    @Test
    void manualAddMergesConvertibleUnitsAndSupportsUpdateDelete() throws Exception {
        String userA = registerUser(uniqueName("shop_a"));
        String userB = registerUser(uniqueName("shop_b"));

        // 新增番茄 500g（能命中 seed 字典 dict_id）
        JsonNode first = data(postJson("/api/v1/shopping/items",
                        Map.of("ingredientName", "番茄", "quantity", "500", "unit", "g"), userA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.merged").value(false))
                .andExpect(jsonPath("$.data.quantity").value("500.00"))
                .andExpect(jsonPath("$.data.unit").value("g")));
        long itemId = first.get("itemId").asLong();

        // 同名且质量单位可换算（1 斤 = 500g）自动合并为 1000.00g
        postJson("/api/v1/shopping/items",
                        Map.of("ingredientName", "番茄", "quantity", "1", "unit", "斤"), userA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemId").value(itemId))
                .andExpect(jsonPath("$.data.merged").value(true))
                .andExpect(jsonPath("$.data.quantity").value("1000.00"))
                .andExpect(jsonPath("$.data.unit").value("g"));

        // 计件单位（个）与质量单位（g）不可换算，另起一项
        JsonNode separate = data(postJson("/api/v1/shopping/items",
                        Map.of("ingredientName", "番茄", "quantity", "3", "unit", "个"), userA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.merged").value(false)));
        assertThat(separate.get("itemId").asLong()).isNotEqualTo(itemId);

        // 参数错误：只填数量不填单位
        postJson("/api/v1/shopping/items", Map.of("ingredientName", "番茄", "quantity", "2"), userA)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));

        // 修改清单项数量（减量建议 0.8 场景）
        putJson("/api/v1/shopping/items/" + itemId, Map.of("quantity", "800", "unit", "g"), userA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value("800.00"));

        // 越权：用户 B 不能修改或删除用户 A 的清单项，返回 404 / 10002
        putJson("/api/v1/shopping/items/" + itemId, Map.of("quantity", "100", "unit", "g"), userB)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
        mvc.perform(delete("/api/v1/shopping/items/" + itemId).header("Authorization", bearer(userB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));

        // 删除清单项置 REMOVED，重复删除仍返回成功；已移除项不可再修改
        mvc.perform(delete("/api/v1/shopping/items/" + itemId).header("Authorization", bearer(userA)))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v1/shopping/items/" + itemId).header("Authorization", bearer(userA)))
                .andExpect(status().isOk());
        putJson("/api/v1/shopping/items/" + itemId, Map.of("quantity", "500", "unit", "g"), userA)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }

    // ---------- API-SHOP-08 弱网勾选同步 & BatchConfirmed 同步事件 ----------

    @Test
    void syncCheckedRejectsStockedAndRemovedItemsWithoutResurrection() throws Exception {
        String name = uniqueName("shop_sync");
        String token = registerUser(name);
        long userId = jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, name);

        long activeId = data(postJson("/api/v1/shopping/items",
                Map.of("ingredientName", "牛奶", "quantity", "1", "unit", "L"), token)).get("itemId").asLong();
        long removedId = data(postJson("/api/v1/shopping/items",
                Map.of("ingredientName", "纸巾", "quantity", "2", "unit", "包"), token)).get("itemId").asLong();
        long stockedId = data(postJson("/api/v1/shopping/items",
                Map.of("ingredientName", "鸡蛋", "quantity", "6", "unit", "个"), token)).get("itemId").asLong();

        // 删除一项
        mvc.perform(delete("/api/v1/shopping/items/" + removedId).header("Authorization", bearer(token)))
                .andExpect(status().isOk());

        // 模拟转入批次并发布 BatchConfirmed 同步事件，将 stockedId 置为 STOCKED
        long batchId = 9001L;
        jdbc.update("UPDATE shopping_item SET buy_status = 'BOUGHT', pre_entry_batch_id = ? WHERE item_id = ?",
                batchId, stockedId);
        eventPublisher.publish(new BatchConfirmed(batchId, userId, List.of(stockedId)));
        // 重复事件无副作用
        eventPublisher.publish(new BatchConfirmed(batchId, userId, List.of(stockedId)));
        String statusAfterEvent = jdbc.queryForObject(
                "SELECT buy_status FROM shopping_item WHERE item_id = ?", String.class, stockedId);
        assertThat(statusAfterEvent).isEqualTo("STOCKED");

        // 离线同步：activeId 成功变 BOUGHT；removedId 与 stockedId 拒绝复活并返回服务端当前状态
        postJson("/api/v1/shopping/items/sync-checked", Map.of("changes", List.of(
                        Map.of("itemId", activeId, "checked", true),
                        Map.of("itemId", removedId, "checked", true),
                        Map.of("itemId", stockedId, "checked", false))), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.results[0].accepted").value(true))
                .andExpect(jsonPath("$.data.results[0].buyStatus").value("BOUGHT"))
                .andExpect(jsonPath("$.data.results[1].accepted").value(false))
                .andExpect(jsonPath("$.data.results[1].buyStatus").value("REMOVED"))
                .andExpect(jsonPath("$.data.results[2].accepted").value(false))
                .andExpect(jsonPath("$.data.results[2].buyStatus").value("STOCKED"));
    }

    // ---------- API-SHOP-09 取消计划菜谱按贡献量回减 ----------

    @Test
    void cancelRecipeSubtractsContributionWithoutAutoDeleting() throws Exception {
        String name = uniqueName("shop_rcp");
        String token = registerUser(name);
        long userId = jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, name);

        long itemId1 = data(postJson("/api/v1/shopping/items",
                Map.of("ingredientName", "土豆", "quantity", "500", "unit", "g"), token)).get("itemId").asLong();
        long itemId2 = data(postJson("/api/v1/shopping/items",
                Map.of("ingredientName", "牛肉", "quantity", "300", "unit", "g"), token)).get("itemId").asLong();

        long recipeId = 888L;
        jdbc.update("INSERT INTO shopping_item_recipe (user_id, shopping_item_id, recipe_id, contribution_quantity) "
                + "VALUES (?, ?, ?, ?), (?, ?, ?, ?)",
                userId, itemId1, recipeId, 200,
                userId, itemId2, recipeId, 300);

        mvc.perform(delete("/api/v1/shopping/recipes/" + recipeId).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].itemId").value(itemId1))
                .andExpect(jsonPath("$.data.items[0].quantity").value("300.00"))
                .andExpect(jsonPath("$.data.items[0].zero").value(false))
                .andExpect(jsonPath("$.data.items[1].itemId").value(itemId2))
                .andExpect(jsonPath("$.data.items[1].quantity").value("0.00"))
                .andExpect(jsonPath("$.data.items[1].zero").value(true));

        // 归零条目未自动删除，贡献记录已清理
        String item2Status = jdbc.queryForObject(
                "SELECT buy_status FROM shopping_item WHERE item_id = ?", String.class, itemId2);
        assertThat(item2Status).isEqualTo("TO_BUY");
        Integer leftLinks = jdbc.queryForObject(
                "SELECT COUNT(*) FROM shopping_item_recipe WHERE user_id = ? AND recipe_id = ?",
                Integer.class, userId, recipeId);
        assertThat(leftLinks).isZero();
    }

    // ---------- API-SHOP-03 按菜谱加入清单（扣库存、单位换算合并、贡献回减联动） ----------

    @Test
    void addFromRecipesDeductsStockMergesUnitsRecordsContributionsAndRevertsOnCancel() throws Exception {
        String admin = adminToken(Role.CONTENT_ADMIN);
        String user = uniqueName("shop_rcp");
        String token = registerUser(user);
        LocalDate today = LocalDate.now(clock);

        // 权限与参数校验
        postJson("/api/v1/shopping/items/from-recipes",
                Map.of("recipes", List.of(Map.of("recipeId", 1))), null)
                .andExpect(status().isUnauthorized());
        postJson("/api/v1/shopping/items/from-recipes",
                Map.of("recipes", List.of(Map.of("recipeId", 1))), admin)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
        postJson("/api/v1/shopping/items/from-recipes",
                Map.of("recipes", List.of()), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        postJson("/api/v1/shopping/items/from-recipes",
                Map.of("recipes", List.of(Map.of("recipeId", 999999)), "source", "MANUAL"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        postJson("/api/v1/shopping/items/from-recipes",
                Map.of("recipes", List.of(Map.of("recipeId", 999999))), token)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40001));

        String tomato = uniqueName("清番");
        String egg = uniqueName("清蛋");
        String potato = uniqueName("清薯");
        String salt = uniqueName("清盐");

        long recipe1 = createPublishedRecipe(admin, uniqueName("选菜番茄蛋"), List.of(
                Map.of("name", tomato, "quantity", "300.00", "unit", "g", "mainIngredient", true),
                Map.of("name", egg, "quantity", "2.00", "unit", "个", "mainIngredient", true),
                Map.of("name", salt, "mainIngredient", false)));
        long recipe2 = createPublishedRecipe(admin, uniqueName("选菜番茄土豆"), List.of(
                Map.of("name", tomato, "quantity", "0.50", "unit", "kg", "mainIngredient", true),
                Map.of("name", potato, "quantity", "400.00", "unit", "g", "mainIngredient", true)));

        // 冰箱已有 200g 番茄和 5 个鸡蛋
        postJson("/api/v1/inventory/foods", Map.of(
                "name", tomato, "category", "VEGETABLE", "quantity", "200", "unit", "g",
                "price", "5.00", "storageZone", "FRIDGE",
                "purchaseDate", today.minusDays(1).toString(), "expireDate", today.plusDays(5).toString()
        ), token).andExpect(status().isOk());
        postJson("/api/v1/inventory/foods", Map.of(
                "name", egg, "category", "EGG_DAIRY", "quantity", "5", "unit", "个",
                "price", "8.00", "storageZone", "FRIDGE",
                "purchaseDate", today.minusDays(1).toString(), "expireDate", today.plusDays(10).toString()
        ), token).andExpect(status().isOk());

        // 清单中已有 2 个土豆（与菜谱 400g 单位不可换算）
        postJson("/api/v1/shopping/items",
                Map.of("ingredientName", potato, "quantity", "2", "unit", "个"), token)
                .andExpect(status().isOk());

        // API-SHOP-03：两道菜一起加入并扣除库存
        JsonNode added = data(postJson("/api/v1/shopping/items/from-recipes", Map.of(
                        "recipes", List.of(
                                Map.of("recipeId", recipe1, "servings", 2),
                                Map.of("recipeId", recipe2, "servings", 2)),
                        "source", "RECIPE",
                        "deductStock", true), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(3)));

        // 验证番茄：300g - 200g(库存) + 0.5kg(500g) = 600.00g，merged=true
        JsonNode tomatoItem = null;
        JsonNode potatoItem = null;
        for (JsonNode it : added.get("items")) {
            if (tomato.equals(it.get("ingredientName").asText())) {
                tomatoItem = it;
            } else if (potato.equals(it.get("ingredientName").asText())) {
                potatoItem = it;
            }
        }
        assertThat(tomatoItem).isNotNull();
        assertThat(tomatoItem.get("quantity").asText()).isEqualTo("600.00");
        assertThat(tomatoItem.get("unit").asText()).isEqualTo("g");
        assertThat(tomatoItem.get("merged").asBoolean()).isTrue();
        assertThat(potatoItem).isNotNull();
        assertThat(potatoItem.get("quantity").asText()).isEqualTo("400.00");
        assertThat(potatoItem.get("merged").asBoolean()).isFalse();

        // skipped 含已满足的鸡蛋及单位不可换算未合并的土豆
        List<String> skipped = new java.util.ArrayList<>();
        added.get("skipped").forEach(n -> skipped.add(n.asText()));
        assertThat(skipped).containsExactlyInAnyOrder(egg, potato);

        // 与 API-SHOP-09 联动：取消 recipe2 后，番茄从 600.00 回减到 100.00，新土豆项归零
        long tomatoItemId = tomatoItem.get("itemId").asLong();
        long potatoItemId = potatoItem.get("itemId").asLong();
        mvc.perform(delete("/api/v1/shopping/recipes/" + recipe2).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[?(@.itemId == " + tomatoItemId + ")].quantity").value("100.00"))
                .andExpect(jsonPath("$.data.items[?(@.itemId == " + tomatoItemId + ")].zero").value(false))
                .andExpect(jsonPath("$.data.items[?(@.itemId == " + potatoItemId + ")].quantity").value("0.00"))
                .andExpect(jsonPath("$.data.items[?(@.itemId == " + potatoItemId + ")].zero").value(true));
    }

    private long createPublishedRecipe(String adminToken, String title,
                                       List<Map<String, Object>> ingredients) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("tags", List.of("家常"));
        body.put("servings", 2);
        body.put("cookTimeMinutes", 15);
        body.put("ingredients", ingredients);
        body.put("steps", List.of("切配", "翻炒"));
        body.put("imageKeys", List.of("recipe/test/shop.jpg"));
        body.put("publish", true);
        return data(postJson("/api/v1/admin/recipe/recipes", body, adminToken)
                .andExpect(status().isOk())).get("recipeId").asLong();
    }
}
