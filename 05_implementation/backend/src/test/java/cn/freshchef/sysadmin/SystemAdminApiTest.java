package cn.freshchef.sysadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.domain.Role;
import cn.freshchef.sysadmin.api.SystemAdminService;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** API-SYS-01～10 与字典匹配。 */
class SystemAdminApiTest extends WebTestBase {

    @Autowired
    private SystemAdminService service;

    private org.springframework.test.web.servlet.ResultActions putJson(String path, Object body, String token)
            throws Exception {
        return mvc.perform(put(path).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private static Map<String, Object> food(String name) {
        Map<String, Object> m = new HashMap<>();
        m.put("stdName", name);
        m.put("itemType", "FOOD");
        m.put("category", "VEGETABLE");
        m.put("defaultZone", "FRIDGE");
        m.put("fridgeDefaultDays", 5);
        m.put("freezerDefaultDays", 30);
        m.put("baseUnit", "g");
        m.put("dailyRatePerPerson", "150.0000");
        return m;
    }

    // ---------- 只有系统管理员能进 ----------

    @Test
    void sysadminEndpointsRejectOtherRoles() throws Exception {
        mvc.perform(get("/api/v1/admin/sysadmin/configs")).andExpect(status().isUnauthorized());
        String content = adminToken(Role.CONTENT_ADMIN);
        String user = registerUser(uniqueName("u"));
        for (String token : List.of(content, user)) {
            mvc.perform(get("/api/v1/admin/sysadmin/accounts").header("Authorization", bearer(token)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(22001));
            mvc.perform(get("/api/v1/admin/sysadmin/audit-logs").header("Authorization", bearer(token)))
                    .andExpect(status().isForbidden());
            mvc.perform(delete("/api/v1/admin/sysadmin/dict-items/1").header("Authorization", bearer(token)))
                    .andExpect(status().isForbidden());
        }
    }

    // ---------- API-SYS-01、02 账号 ----------

    @Test
    void listBanAndUnbanAccounts() throws Exception {
        String admin = adminToken(Role.SYSTEM_ADMIN);
        String name = uniqueName("victim");
        String userToken = registerUser(name);
        long userId = jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, name);

        mvc.perform(get("/api/v1/admin/sysadmin/accounts").param("keyword", name).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].username").value(name))
                .andExpect(jsonPath("$.data.list[0].wechatBound").value(false))
                .andExpect(jsonPath("$.data.list[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.data.bannedCount").isNumber());

        putJson("/api/v1/admin/sysadmin/accounts/" + userId + "/status", Map.of("action", "BAN", "reason", "短"), admin)
                .andExpect(jsonPath("$.code").value(10001));
        putJson("/api/v1/admin/sysadmin/accounts/" + userId + "/status",
                Map.of("action", "BAN", "reason", "批量刷接口异常"), admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountStatus").value("BANNED"));
        mvc.perform(get("/api/v1/profile").header("Authorization", bearer(userToken)))
                .andExpect(status().isUnauthorized());
        postJson("/api/v1/auth/login", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(jsonPath("$.code").value(20004));

        putJson("/api/v1/admin/sysadmin/accounts/" + userId + "/status",
                Map.of("action", "UNBAN", "reason", "申诉核实无误"), admin)
                .andExpect(jsonPath("$.data.accountStatus").value("NORMAL"));
        postJson("/api/v1/auth/login", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(jsonPath("$.code").value(0));
        putJson("/api/v1/admin/sysadmin/accounts/999999/status", Map.of("action", "BAN", "reason", "不存在的账号"), admin)
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCannotBanSelf() throws Exception {
        String name = uniqueName("self");
        long id = insertAccount(name, Role.SYSTEM_ADMIN);
        String token = data(postJson("/api/v1/admin/auth/login", Map.of("username", name, "password", PASSWORD), null))
                .get("token").asText();
        putJson("/api/v1/admin/sysadmin/accounts/" + id + "/status", Map.of("action", "BAN", "reason", "测试自我封禁"), token)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
    }

    // ---------- API-SYS-03～05 参数 ----------

    @Test
    void updateValidateAndResetConfigs() throws Exception {
        String admin = adminToken(Role.SYSTEM_ADMIN);
        mvc.perform(get("/api/v1/admin/sysadmin/configs").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list.length()").value(10));

        putJson("/api/v1/admin/sysadmin/configs",
                Map.of("items", List.of(Map.of("configKey", "fridgeNearDays", "configValue", "4"))), admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[?(@.configKey=='fridgeNearDays')].configValue").value("4"));
        // 越界、阈值关系不成立、未知键：整批拒绝
        putJson("/api/v1/admin/sysadmin/configs", Map.of("items", List.of(
                Map.of("configKey", "maxLoginAttempts", "configValue", "6"),
                Map.of("configKey", "lockDurationMinutes", "configValue", "500"))), admin)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(22002));
        putJson("/api/v1/admin/sysadmin/configs",
                Map.of("items", List.of(Map.of("configKey", "fridgeUrgentDays", "configValue", "4"))), admin)
                .andExpect(jsonPath("$.code").value(22002));
        putJson("/api/v1/admin/sysadmin/configs",
                Map.of("items", List.of(Map.of("configKey", "unknownKey", "configValue", "1"))), admin)
                .andExpect(jsonPath("$.code").value(22002));
        putJson("/api/v1/admin/sysadmin/configs", Map.of("items", List.of()), admin)
                .andExpect(jsonPath("$.code").value(10001));
        assertThat(jdbc.queryForObject("SELECT config_value FROM system_config WHERE config_key = 'maxLoginAttempts'",
                String.class)).isEqualTo("5");

        mvc.perform(post("/api/v1/admin/sysadmin/configs/reset").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[?(@.configKey=='fridgeNearDays')].configValue").value("3"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_log WHERE action IN ('CONFIG_UPDATE', 'CONFIG_RESET')",
                Integer.class)).isGreaterThanOrEqualTo(2);
    }

    // ---------- API-SYS-06～09 字典与 match ----------

    @Test
    void dictionaryCrudAndMatch() throws Exception {
        String admin = adminToken(Role.SYSTEM_ADMIN);
        String name = uniqueName("菜心");
        long id = data(postJson("/api/v1/admin/sysadmin/dict-items", food(name), admin)).get("dictId").asLong();
        postJson("/api/v1/admin/sysadmin/dict-items", food(name), admin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(22003));

        mvc.perform(get("/api/v1/admin/sysadmin/dict-items").param("keyword", name).header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].baseUnit").value("g"))
                .andExpect(jsonPath("$.data.list[0].dailyRatePerPerson").value("150.0000"));
        assertThat(service.match(" " + name + " ")).isPresent().get()
                .satisfies(v -> assertThat(v.fridgeDefaultDays()).isEqualTo(5));
        assertThat(service.match("不存在的食材")).isEmpty();

        Map<String, Object> changed = food(name);
        changed.put("fridgeDefaultDays", 7);
        changed.remove("freezerDefaultDays");
        putJson("/api/v1/admin/sysadmin/dict-items/" + id, changed, admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dictId").value(id));
        assertThat(service.match(name).orElseThrow().freezerDefaultDays()).isNull();

        mvc.perform(delete("/api/v1/admin/sysadmin/dict-items/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        assertThat(service.match(name)).isEmpty();
        mvc.perform(delete("/api/v1/admin/sysadmin/dict-items/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void dictionaryValidatesTypeAndRanges() throws Exception {
        String admin = adminToken(Role.SYSTEM_ADMIN);
        Map<String, Object> bad = food(uniqueName("坏"));
        bad.put("category", "HOUSEHOLD");
        postJson("/api/v1/admin/sysadmin/dict-items", bad, admin).andExpect(jsonPath("$.code").value(10001));
        bad = food(uniqueName("坏"));
        bad.put("fridgeDefaultDays", 400);
        postJson("/api/v1/admin/sysadmin/dict-items", bad, admin).andExpect(jsonPath("$.code").value(10001));
        bad = food(uniqueName("坏"));
        bad.remove("baseUnit");
        postJson("/api/v1/admin/sysadmin/dict-items", bad, admin).andExpect(jsonPath("$.code").value(10001));
        Map<String, Object> nonFood = Map.of("stdName", uniqueName("纸巾"), "itemType", "NON_FOOD", "category", "HOUSEHOLD");
        postJson("/api/v1/admin/sysadmin/dict-items", nonFood, admin).andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void seedDictionaryAndAdminsAreUsable() throws Exception {
        String token = data(postJson("/api/v1/admin/auth/login", Map.of("username", "sysadmin", "password", "Admin2026"), null))
                .get("token").asText();
        JsonNode page = data(mvc.perform(get("/api/v1/admin/sysadmin/dict-items").param("size", "100")
                .header("Authorization", bearer(token))));
        assertThat(page.get("total").asInt()).isGreaterThanOrEqualTo(40);
        assertThat(service.match("番茄")).isPresent();
        postJson("/api/v1/admin/auth/login", Map.of("username", "contentadmin", "password", "Admin2026"), null)
                .andExpect(jsonPath("$.data.role").value("CONTENT_ADMIN"));
    }

    // ---------- API-SYS-10 审计 ----------

    @Test
    void auditLogQueryIsReadOnlyAndMasked() throws Exception {
        String admin = adminToken(Role.SYSTEM_ADMIN);
        putJson("/api/v1/admin/sysadmin/configs",
                Map.of("items", List.of(Map.of("configKey", "llmDailyLimit", "configValue", "12"))), admin);
        JsonNode page = data(mvc.perform(get("/api/v1/admin/sysadmin/audit-logs").param("action", "CONFIG_UPDATE")
                .header("Authorization", bearer(admin))));
        assertThat(page.get("total").asLong()).isPositive();
        JsonNode first = page.get("list").get(0);
        assertThat(first.get("afterValue").get("llmDailyLimit").asText()).isEqualTo("12");
        assertThat(first.get("result").asText()).isEqualTo("SUCCESS");
        assertThat(first.get("traceId").asText()).isNotBlank();

        mvc.perform(get("/api/v1/admin/sysadmin/audit-logs").param("from", "2026-01-01T00:00:00+08:00")
                        .param("to", "2026-06-01T00:00:00+08:00").header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/admin/sysadmin/audit-logs").param("size", "500").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.code").value(10001));
    }
}
