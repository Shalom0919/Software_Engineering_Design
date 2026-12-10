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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** API-RCP-01～04、08～15 与配料缩放服务测试。 */
class RecipeApiTest extends WebTestBase {

    @Autowired
    private RecipeService recipeService;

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
                        .param("published", "false")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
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
}
