package cn.freshchef.recipe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.domain.Role;
import cn.freshchef.recipe.api.IngredientPlan;
import cn.freshchef.recipe.api.RecipePlanCommand;
import cn.freshchef.recipe.api.RecipeService;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** API-RCP-01～15 完整接口与配料缩放、临期匹配、扣减预览/确认测试。 */
class RecipeApiTest extends WebTestBase {

    @Autowired
    private RecipeService recipeService;

    @Autowired
    private Clock clock;

    private ResultActions putJson(String path, Object body, String token) throws Exception {
        return mvc.perform(put(path).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private ResultActions patchJson(String path, Object body, String token) throws Exception {
        return mvc.perform(patch(path).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private static Map<String, Object> officialRecipeBody(String title, boolean publish) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("tags", List.of("快手菜", "家常"));
        body.put("servings", 2);
        body.put("cookTimeMinutes", 15);
        body.put("ingredients", List.of(
                Map.of("name", "西红柿", "quantity", "200.00", "unit", "g", "mainIngredient", true),
                Map.of("name", "鸡蛋", "quantity", "3.00", "unit", "个", "mainIngredient", true),
                Map.of("name", "盐", "mainIngredient", false)));
        body.put("steps", List.of("番茄切块，鸡蛋打散", "先炒蛋再炒番茄出汁混合"));
        body.put("imageKeys", List.of("recipe/1/tomato_egg.jpg"));
        body.put("publish", publish);
        return body;
    }

    // ---------- 权限校验 ----------

    @Test
    void adminRecipeEndpointsRejectGuestUserAndSystemAdmin() throws Exception {
        mvc.perform(get("/api/v1/admin/recipe/recipes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/recipe/tips")).andExpect(status().isUnauthorized());
        String user = registerUser(uniqueName("rcp_u"));
        String sysAdmin = adminToken(Role.SYSTEM_ADMIN);
        for (String token : List.of(user, sysAdmin)) {
            mvc.perform(get("/api/v1/admin/recipe/recipes").header("Authorization", bearer(token)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(22001));
            postJson("/api/v1/admin/recipe/recipes", officialRecipeBody("越权菜谱", true), token)
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/admin/recipe/tips").header("Authorization", bearer(token)))
                    .andExpect(status().isForbidden());
            mvc.perform(delete("/api/v1/admin/recipe/tips/1").header("Authorization", bearer(token)))
                    .andExpect(status().isForbidden());
        }
    }

    // ---------- API-RCP-08～11 & 01～02 官方菜谱生命周期与公开浏览 ----------

    @Test
    void officialRecipeCrudStatusAndPublicBrowseDetail() throws Exception {
        String admin = adminToken(Role.CONTENT_ADMIN);
        String uniqueTitle = uniqueName("番茄炒蛋");

        // 新增草稿：游客不可见，管理端可见
        JsonNode created = data(postJson("/api/v1/admin/recipe/recipes", officialRecipeBody(uniqueTitle, false), admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.version").value(0)));
        long recipeId = created.get("recipeId").asLong();

        mvc.perform(get("/api/v1/recipe/recipes/" + recipeId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40001));
        mvc.perform(get("/api/v1/admin/recipe/recipes")
                        .param("keyword", uniqueTitle)
                        .param("source", "OFFICIAL")
                        .param("auditStatus", "DRAFT")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].ingredients[0].name").value("西红柿"))
                .andExpect(jsonPath("$.data.list[0].ingredients[2].mainIngredient").value(false))
                .andExpect(jsonPath("$.data.list[0].steps[0]").value("番茄切块，鸡蛋打散"))
                .andExpect(jsonPath("$.data.list[0].tags[0]").value("快手菜"))
                .andExpect(jsonPath("$.data.list[0].servings").value(2))
                .andExpect(jsonPath("$.data.list[0].cookTimeMinutes").value(15))
                .andExpect(jsonPath("$.data.list[0].imageUrls[0]").value("recipe/1/tomato_egg.jpg"))
                .andExpect(jsonPath("$.data.list[0].recipeId").value(recipeId));

        // 修改官方菜谱（版本号递增为 1，直接发布）
        Map<String, Object> updateBody = officialRecipeBody(uniqueTitle + "升级", true);
        updateBody.put("version", 0);
        putJson("/api/v1/admin/recipe/recipes/" + recipeId, updateBody, admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(1));

        // 过期版本号修改触发 40003 冲突
        putJson("/api/v1/admin/recipe/recipes/" + recipeId, updateBody, admin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40003));

        // 设为精选（version 1 -> 2）
        patchJson("/api/v1/admin/recipe/recipes/" + recipeId + "/status",
                Map.of("version", 1, "featured", true), admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.featured").value(true))
                .andExpect(jsonPath("$.data.version").value(2));

        // 公开列表：按菜名、按配料名、按标签、按精选搜索
        mvc.perform(get("/api/v1/recipe/recipes")
                        .param("keyword", "西红柿")
                        .param("tag", "快手菜")
                        .param("featured", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[?(@.recipeId == " + recipeId + ")].coverUrl")
                        .value("recipe/1/tomato_egg.jpg"));

        // 公开详情：游客指定 servings=3 时，200g -> 300.00g，3个 -> 4.50个，适量盐仍为 null
        mvc.perform(get("/api/v1/recipe/recipes/" + recipeId).param("servings", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value(uniqueTitle + "升级"))
                .andExpect(jsonPath("$.data.servings").value(2))
                .andExpect(jsonPath("$.data.authorNickname").value("鲜厨官方"))
                .andExpect(jsonPath("$.data.favorited").value(false))
                .andExpect(jsonPath("$.data.ingredients[0].quantity").value("300.00"))
                .andExpect(jsonPath("$.data.ingredients[1].quantity").value("4.50"))
                .andExpect(jsonPath("$.data.ingredients[2].quantity").doesNotExist());

        // 登录用户改居家人数为 4 后不传 servings，默认按 4 人缩放（200g -> 400.00g）
        String userToken = registerUser(uniqueName("rcp_member"));
        patchJson("/api/v1/profile/household-size", Map.of("householdSize", 4), userToken)
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/recipe/recipes/" + recipeId).header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ingredients[0].quantity").value("400.00"));

        // 内部配料计划方法验证
        RecipePlanCommand planCmd = new RecipePlanCommand();
        planCmd.setRecipeId(recipeId);
        planCmd.setServings(4);
        IngredientPlan plan = recipeService.ingredients(null, planCmd);
        assertThat(plan.targetServings()).isEqualTo(4);
        assertThat(plan.items().get(0).quantity()).isEqualByComparingTo(new BigDecimal("400.00"));
        assertThat(plan.items().get(2).quantity()).isNull();

        // 下架必须带 >=5 字原因；下架后游客返回 40001
        patchJson("/api/v1/admin/recipe/recipes/" + recipeId + "/status",
                Map.of("version", 2, "auditStatus", "TAKEN_DOWN", "reason", "太短"), admin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        patchJson("/api/v1/admin/recipe/recipes/" + recipeId + "/status",
                Map.of("version", 2, "auditStatus", "TAKEN_DOWN", "reason", "配图模糊待替换后重新上架"), admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value("TAKEN_DOWN"))
                .andExpect(jsonPath("$.data.version").value(3));
        mvc.perform(get("/api/v1/recipe/recipes/" + recipeId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40001));
    }

    @Test
    void recipeValidationRejectsInvalidParams() throws Exception {
        String admin = adminToken(Role.CONTENT_ADMIN);
        // 缺少主料
        Map<String, Object> noMain = officialRecipeBody("纯调料菜", true);
        noMain.put("ingredients", List.of(Map.of("name", "盐", "mainIngredient", false)));
        postJson("/api/v1/admin/recipe/recipes", noMain, admin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));

        // 图片超过 3 张返回 11001
        Map<String, Object> tooManyImgs = officialRecipeBody("多图菜谱", true);
        tooManyImgs.put("imageKeys", List.of("a.jpg", "b.jpg", "c.jpg", "d.jpg"));
        postJson("/api/v1/admin/recipe/recipes", tooManyImgs, admin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(11001));

        // 详情页份数越界返回 10001
        mvc.perform(get("/api/v1/recipe/recipes/1").param("servings", "99"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
    }

    // ---------- API-RCP-12～15 & 03～04 保鲜常识 ----------

    @Test
    void freshnessTipCrudAndPublicVisibility() throws Exception {
        String admin = adminToken(Role.CONTENT_ADMIN);
        String tipTitle = uniqueName("绿叶菜保鲜");
        String longContent = "洗净后一定要彻底沥干水分，再用厨房纸包裹装入保鲜袋，放入冰箱冷藏室蔬果抽屉，可延长保鲜三到五天以上。".repeat(2);

        // 新增已发布常识
        long tipId = data(postJson("/api/v1/admin/recipe/tips",
                        Map.of("title", tipTitle, "content", longContent, "published", true), admin)
                .andExpect(status().isOk()))
                .get("tipId").asLong();

        // 游客端列表（summary 截断 60 字）与详情
        mvc.perform(get("/api/v1/recipe/tips").param("keyword", tipTitle))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].tipId").value(tipId))
                .andExpect(jsonPath("$.data.list[0].summary").value(longContent.substring(0, 60)));
        mvc.perform(get("/api/v1/recipe/tips/" + tipId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value(tipTitle))
                .andExpect(jsonPath("$.data.content").value(longContent));

        // 修改为未发布：游客端详情返回 10002，管理端仍可见
        putJson("/api/v1/admin/recipe/tips/" + tipId,
                Map.of("title", tipTitle + "修订", "content", "保持干燥冷藏", "published", false), admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tipId").value(tipId));
        mvc.perform(get("/api/v1/recipe/tips/" + tipId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
        mvc.perform(get("/api/v1/admin/recipe/tips")
                        .param("keyword", tipTitle)
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].content").value("保持干燥冷藏"));
        mvc.perform(get("/api/v1/admin/recipe/tips")
                        .param("keyword", tipTitle)
                        .param("published", "false")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].content").value("保持干燥冷藏"))
                .andExpect(jsonPath("$.data.total").value(1));

        // 参数错误：标题太短
        postJson("/api/v1/admin/recipe/tips", Map.of("title", "短", "content", "正文"), admin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));

        // 逻辑删除后管理端不可见，再次删除返回 404
        mvc.perform(delete("/api/v1/admin/recipe/tips/" + tipId).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v1/admin/recipe/tips/" + tipId).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }

    // ---------- API-RCP-02 stockState & API-RCP-05 本地临期加权匹配 ----------

    @Test
    void detailStockStateAndLocalWeightedMatchWithAllergyAndOverdueRules() throws Exception {
        String admin = adminToken(Role.CONTENT_ADMIN);
        String user = uniqueName("rcp_match");
        String token = registerUser(user);
        LocalDate today = LocalDate.now(clock);

        // 权限与参数校验
        postJson("/api/v1/recipe/match", Map.of(), null).andExpect(status().isUnauthorized());
        postJson("/api/v1/recipe/match", Map.of(), admin)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
        postJson("/api/v1/recipe/match", Map.of("maxMinutes", 0), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));

        String ingUrgent = uniqueName("茄");
        String ingNormal = uniqueName("蛋");
        String ingPotato = uniqueName("薯");
        String ingPeanut = uniqueName("花生");
        String ingExpired = uniqueName("过期瓜");

        // 准备三道官方已发布菜谱
        long urgentRecipeId = createPublishedRecipe(admin, uniqueName("临期茄子炒蛋"), 15, 2, List.of(
                Map.of("name", ingUrgent, "quantity", "200.00", "unit", "g", "mainIngredient", true),
                Map.of("name", ingNormal, "quantity", "2.00", "unit", "个", "mainIngredient", true),
                Map.of("name", "盐", "mainIngredient", false)));
        long normalRecipeId = createPublishedRecipe(admin, uniqueName("普通土豆炒蛋"), 10, 2, List.of(
                Map.of("name", ingPotato, "quantity", "300.00", "unit", "g", "mainIngredient", true),
                Map.of("name", ingNormal, "quantity", "2.00", "unit", "个", "mainIngredient", true)));
        long allergyRecipeId = createPublishedRecipe(admin, uniqueName("花生拌茄子"), 10, 2, List.of(
                Map.of("name", ingUrgent, "quantity", "200.00", "unit", "g", "mainIngredient", true),
                Map.of("name", ingPeanut, "quantity", "50.00", "unit", "g", "mainIngredient", true)));
        long expiredOnlyRecipeId = createPublishedRecipe(admin, uniqueName("过期瓜汤"), 10, 2, List.of(
                Map.of("name", ingExpired, "quantity", "200.00", "unit", "g", "mainIngredient", true)));

        // 入库：临期茄子(URGENT)、普通鸡蛋(NORMAL)、普通土豆(NORMAL)、花生(NORMAL)及一条已过期食材(OVERDUE)
        long urgentFoodId = addInventoryFood(token, ingUrgent, "VEGETABLE", "300", "g",
                today.minusDays(1), today.plusDays(1));
        long normalEggId = addInventoryFood(token, ingNormal, "EGG_DAIRY", "6", "个",
                today.minusDays(1), today.plusDays(10));
        long normalPotatoId = addInventoryFood(token, ingPotato, "VEGETABLE", "500", "g",
                today.minusDays(1), today.plusDays(10));
        addInventoryFood(token, ingPeanut, "OTHER_FOOD", "200", "g",
                today.minusDays(1), today.plusDays(30));
        long expiredFoodId = addInventoryFood(token, ingExpired, "VEGETABLE", "200", "g",
                today.minusDays(5), today.minusDays(1));
        assertThat(expiredFoodId).isPositive();

        // API-RCP-02：游客不返回 stockState；登录用户区分 HAVE_URGENT / HAVE / MISSING，过期食材算 MISSING
        mvc.perform(get("/api/v1/recipe/recipes/" + urgentRecipeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ingredients[0].stockState").doesNotExist());
        mvc.perform(get("/api/v1/recipe/recipes/" + urgentRecipeId).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ingredients[0].stockState").value("HAVE_URGENT"))
                .andExpect(jsonPath("$.data.ingredients[1].stockState").value("HAVE"))
                .andExpect(jsonPath("$.data.ingredients[2].stockState").value("MISSING"));
        mvc.perform(get("/api/v1/recipe/recipes/" + expiredOnlyRecipeId).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ingredients[0].stockState").value("MISSING"));

        // 设置用户忌口为花生
        putJson("/api/v1/profile", Map.of(
                        "nickname", "测试用户",
                        "householdSize", 2,
                        "allergies", List.of(ingPeanut),
                        "reminderTime", "09:00"), token)
                .andExpect(status().isOk());

        // API-RCP-05：全库匹配，临期加权得分 1.25 排在普通 1.00 前，忌口菜谱与过期菜谱均被剔除
        JsonNode allMatch = data(postJson("/api/v1/recipe/match", Map.of(), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchMode").value("ALL"))
                .andExpect(jsonPath("$.data.list[0].recipeId").value(urgentRecipeId))
                .andExpect(jsonPath("$.data.list[0].score").value("1.25"))
                .andExpect(jsonPath("$.data.list[0].hitRate").value("1.00"))
                .andExpect(jsonPath("$.data.list[0].urgentHits[0]").value(ingUrgent))
                .andExpect(jsonPath("$.data.list[1].recipeId").value(normalRecipeId))
                .andExpect(jsonPath("$.data.list[1].score").value("1.00")));
        List<Long> matchedIds = new java.util.ArrayList<>();
        allMatch.get("list").forEach(n -> matchedIds.add(n.get("recipeId").asLong()));
        assertThat(matchedIds).doesNotContain(allergyRecipeId, expiredOnlyRecipeId);

        // maxMinutes=12 过滤掉 15 分钟菜谱
        postJson("/api/v1/recipe/match", Map.of("maxMinutes", 12), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].recipeId").value(normalRecipeId));

        // 指定 foodIds（同时选中茄子和鸡蛋 -> 仅临期茄子炒蛋含全部所选，matchMode=ALL）
        postJson("/api/v1/recipe/match", Map.of("foodIds", List.of(urgentFoodId, normalEggId)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchMode").value("ALL"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].recipeId").value(urgentRecipeId));

        // 指定 foodIds（同时选中茄子和土豆 -> 无菜谱含全部所选，降级 matchMode=PARTIAL，按加权得分排序）
        postJson("/api/v1/recipe/match", Map.of("foodIds", List.of(urgentFoodId, normalPotatoId)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchMode").value("PARTIAL"))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list[0].recipeId").value(urgentRecipeId));
    }

    // ---------- API-RCP-06 扣减预览（FEFO & 单位不匹配）& API-RCP-07 确认扣减（幂等 & 事务回滚） ----------

    @Test
    void halfDeductionKeepsFoodAvailableUntilTheFinalPortion() throws Exception {
        String admin = adminToken(Role.CONTENT_ADMIN);
        String token = registerUser(uniqueName("rcp_half"));
        String egg = uniqueName("鸡蛋");
        long recipeId = createPublishedRecipe(admin, uniqueName("炖蛋"), 15, 2, List.of(
                Map.of("name", egg, "quantity", "3.00", "unit", "个", "mainIngredient", true)));
        LocalDate today = LocalDate.now(clock);
        long foodId = addInventoryFood(token, egg, "EGG_DAIRY", "6", "个", today, today.plusDays(30));
        String path = "/api/v1/recipe/recipes/" + recipeId + "/deduction";
        for (int n = 1; n <= 2; n++) {
            postJson(path, Map.of("operationId", "half-" + n,
                    "lines", List.of(Map.of("foodId", foodId, "quantity", "3.00", "unit", "个"))), token)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.foods[0].remainingQuantity").value(n == 1 ? "3.00" : "0.00"))
                    .andExpect(jsonPath("$.data.foods[0].status").value(n == 1 ? "NORMAL" : "CONSUMED"));
        }
    }

    @Test
    void deductionPreviewFefoAndConfirmAtomicityIdempotency() throws Exception {
        String admin = adminToken(Role.CONTENT_ADMIN);
        String token = registerUser(uniqueName("rcp_deduct"));
        LocalDate today = LocalDate.now(clock);

        String tomato = uniqueName("扣番");
        String chicken = uniqueName("扣鸡");
        String scallion = uniqueName("扣葱");

        long recipeId = createPublishedRecipe(admin, uniqueName("番茄焖鸡"), 20, 2, List.of(
                Map.of("name", tomato, "quantity", "200.00", "unit", "g", "mainIngredient", true),
                Map.of("name", chicken, "quantity", "200.00", "unit", "g", "mainIngredient", true),
                Map.of("name", scallion, "quantity", "50.00", "unit", "g", "mainIngredient", false),
                Map.of("name", "盐", "mainIngredient", false)));

        // 未登录 401、不存在菜谱 40001、份数越界 10001
        postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction-preview", Map.of(), null)
                .andExpect(status().isUnauthorized());
        postJson("/api/v1/recipe/recipes/999999/deduction-preview", Map.of(), token)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40001));
        postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction-preview", Map.of("servings", 99), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));

        // 番茄两批（先入晚过期、后入早过期，验证预览严格按 expireDate 升序 FEFO）
        long laterBatchId = addInventoryFood(token, tomato, "VEGETABLE", "300", "g",
                today.minusDays(1), today.plusDays(6));
        long earlierBatchId = addInventoryFood(token, tomato, "VEGETABLE", "150", "g",
                today.minusDays(2), today.plusDays(1));
        // 鸡肉单位为“个”，与菜谱“g”不可换算
        long chickenBatchId = addInventoryFood(token, chicken, "MEAT", "2", "个",
                today.minusDays(1), today.plusDays(4));

        // API-RCP-06：servings=4 -> 需 400g 番茄（早批 150g + 晚批 250g）、鸡肉 unitMismatch=true、葱和盐进 skipped
        JsonNode preview = data(postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction-preview",
                        Map.of("servings", 4), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.operationId").isNotEmpty())
                .andExpect(jsonPath("$.data.lines.length()").value(3))
                .andExpect(jsonPath("$.data.lines[0].foodId").value(earlierBatchId))
                .andExpect(jsonPath("$.data.lines[0].deductQuantity").value("150.00"))
                .andExpect(jsonPath("$.data.lines[0].unitMismatch").value(false))
                .andExpect(jsonPath("$.data.lines[1].foodId").value(laterBatchId))
                .andExpect(jsonPath("$.data.lines[1].deductQuantity").value("250.00"))
                .andExpect(jsonPath("$.data.lines[1].unitMismatch").value(false))
                .andExpect(jsonPath("$.data.lines[2].foodId").value(chickenBatchId))
                .andExpect(jsonPath("$.data.lines[2].unitMismatch").value(true))
                .andExpect(jsonPath("$.data.lines[2].deductQuantity").doesNotExist()));
        String opId = preview.get("operationId").asText();
        List<String> skipped = new java.util.ArrayList<>();
        preview.get("skipped").forEach(n -> skipped.add(n.asText()));
        assertThat(skipped).containsExactlyInAnyOrder(scallion, "盐");

        // API-RCP-07 参数错误与单位不可换算（30003）
        postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction",
                        Map.of("operationId", "bad-empty", "lines", List.of()), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction", Map.of(
                        "operationId", "unit-mismatch-" + opId,
                        "lines", List.of(Map.of("foodId", chickenBatchId, "quantity", "200", "unit", "g"))), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(30003));

        // API-RCP-07 正常多批扣减（早批归零转 CONSUMED，晚批剩 50.00）
        Map<String, Object> confirmBody = Map.of(
                "operationId", opId,
                "lines", List.of(
                        Map.of("foodId", earlierBatchId, "quantity", "150.00", "unit", "g"),
                        Map.of("foodId", laterBatchId, "quantity", "250.00", "unit", "g")));
        JsonNode confirmed = data(postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction", confirmBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logIds.length()").value(2))
                .andExpect(jsonPath("$.data.foods[0].foodId").value(earlierBatchId))
                .andExpect(jsonPath("$.data.foods[0].remainingQuantity").value("0.00"))
                .andExpect(jsonPath("$.data.foods[0].status").value("CONSUMED"))
                .andExpect(jsonPath("$.data.foods[1].foodId").value(laterBatchId))
                .andExpect(jsonPath("$.data.foods[1].remainingQuantity").value("50.00")));
        long firstLogId = confirmed.get("logIds").get(0).asLong();

        // 相同 operationId 幂等重试返回原流水编号，不重复扣减
        postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction", confirmBody, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logIds[0]").value(firstLogId));

        // 任一批余量不足触发 40002 且整事务回滚（第一行扣鸡肉 1 个不会生效）
        postJson("/api/v1/recipe/recipes/" + recipeId + "/deduction", Map.of(
                        "operationId", "rollback-" + opId,
                        "lines", List.of(
                                Map.of("foodId", chickenBatchId, "quantity", "1", "unit", "个"),
                                Map.of("foodId", laterBatchId, "quantity", "100.00", "unit", "g"))), token)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40002));
        BigDecimal chickenQty = jdbc.queryForObject(
                "SELECT quantity FROM food_item WHERE food_id = ?", BigDecimal.class, chickenBatchId);
        assertThat(chickenQty).isEqualByComparingTo(new BigDecimal("2.00"));
    }

    private long createPublishedRecipe(String adminToken, String title, int cookMinutes, int servings,
                                       List<Map<String, Object>> ingredients) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("tags", List.of("家常"));
        body.put("servings", servings);
        body.put("cookTimeMinutes", cookMinutes);
        body.put("ingredients", ingredients);
        body.put("steps", List.of("备料", "下锅炒熟"));
        body.put("imageKeys", List.of("recipe/test/cover.jpg"));
        body.put("publish", true);
        return data(postJson("/api/v1/admin/recipe/recipes", body, adminToken)
                .andExpect(status().isOk())).get("recipeId").asLong();
    }

    private long addInventoryFood(String userToken, String name, String category, String quantity, String unit,
                                  LocalDate purchaseDate, LocalDate expireDate) throws Exception {
        return data(postJson("/api/v1/inventory/foods", Map.of(
                "name", name,
                "category", category,
                "quantity", quantity,
                "unit", unit,
                "price", "10.00",
                "storageZone", "FRIDGE",
                "purchaseDate", purchaseDate.toString(),
                "expireDate", expireDate.toString()
        ), userToken).andExpect(status().isOk())).get("foodId").asLong();
    }
}
