package cn.freshchef.shopping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.DomainEventPublisher;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.event.BatchConfirmed;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** API-SHOP-02、05、07、08、09 与 BatchConfirmed 同步事件监听测试。 */
class ShoppingApiTest extends WebTestBase {

    @Autowired
    private DomainEventPublisher eventPublisher;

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
}
