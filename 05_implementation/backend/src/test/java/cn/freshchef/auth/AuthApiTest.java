package cn.freshchef.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.Role;
import cn.freshchef.integration.api.WechatGateway;
import cn.freshchef.integration.api.WechatIdentity;
import cn.freshchef.support.WebTestBase;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

/** API-AUTH-01～09：正常、参数错误、越权/未登录三类用例，以及登录风控。 */
class AuthApiTest extends WebTestBase {

    @MockBean
    private WechatGateway wechatGateway;

    private void wechatReturns(String openId) {
        WechatIdentity identity = new WechatIdentity();
        identity.setOpenId(openId);
        when(wechatGateway.exchangeCode(anyString())).thenReturn(identity);
    }

    // ---------- API-AUTH-03 注册 ----------

    @Test
    void registerCreatesUserWithDefaultProfileAndLogsIn() throws Exception {
        String name = uniqueName("reg");
        postJson("/api/v1/auth/register", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.nickname").value(name))
                .andExpect(jsonPath("$.data.role").doesNotExist());
        assertThat(jdbc.queryForObject("SELECT household_size FROM user_profile p JOIN user_account a "
                + "ON p.user_id = a.user_id WHERE a.username = ?", Integer.class, name)).isEqualTo(2);
    }

    @Test
    void registerRejectsWeakPasswordAndDuplicateName() throws Exception {
        postJson("/api/v1/auth/register", Map.of("username", uniqueName("weak"), "password", "alllower1"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        String name = uniqueName("dup");
        registerUser(name);
        postJson("/api/v1/auth/register", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(20006));
    }

    // ---------- API-AUTH-01 账密登录与风控 ----------

    @Test
    void loginReturnsUserSession() throws Exception {
        String name = uniqueName("login");
        registerUser(name);
        postJson("/api/v1/auth/login", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("USER"))
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.wechatBound").value(false));
    }

    @Test
    void loginRejectsBadParamsAndAdminAccount() throws Exception {
        postJson("/api/v1/auth/login", Map.of("username", "ab", "password", PASSWORD), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        String admin = uniqueName("adm");
        insertAccount(admin, Role.SYSTEM_ADMIN);
        postJson("/api/v1/auth/login", Map.of("username", admin, "password", PASSWORD), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(20009));
    }

    @Test
    void fiveWrongPasswordsLockTheAccountButKeepExistingSessions() throws Exception {
        String name = uniqueName("lock");
        String token = registerUser(name);
        for (int i = 1; i <= 4; i++) {
            postJson("/api/v1/auth/login", Map.of("username", name, "password", "Wrong2026x"), null)
                    .andExpect(jsonPath("$.code").value(20002))
                    .andExpect(jsonPath("$.message").value("用户名或密码错误，还可尝试 " + (5 - i) + " 次"));
        }
        postJson("/api/v1/auth/login", Map.of("username", name, "password", "Wrong2026x"), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(20003));
        postJson("/api/v1/auth/login", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(jsonPath("$.code").value(20003));
        mvc.perform(get("/api/v1/auth/security").header("Authorization", bearer(token)))
                .andExpect(status().isOk());

        // 锁定到期后自动恢复
        jdbc.update("UPDATE user_account SET lock_until = DATEADD('MINUTE', -1, NOW()) WHERE username = ?", name);
        postJson("/api/v1/auth/login", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(jsonPath("$.code").value(0));
        assertThat(jdbc.queryForObject("SELECT account_status FROM user_account WHERE username = ?", String.class, name))
                .isEqualTo("NORMAL");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_log WHERE action = 'ACCOUNT_LOCK' AND target = "
                + "(SELECT CONCAT('user:', user_id) FROM user_account WHERE username = ?)", Integer.class, name))
                .isEqualTo(1);
    }

    @Test
    void unknownUserGetsGenericErrorAndAnonymousAudit() throws Exception {
        String name = uniqueName("ghost");
        postJson("/api/v1/auth/login", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(20002));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_log WHERE target = ? AND operator_id IS NULL "
                + "AND result = 'FAIL'", Integer.class, "username:" + name)).isEqualTo(1);
    }

    @Test
    void bannedUserCannotLogin() throws Exception {
        String name = uniqueName("banned");
        registerUser(name);
        jdbc.update("UPDATE user_account SET account_status = 'BANNED' WHERE username = ?", name);
        postJson("/api/v1/auth/login", Map.of("username", name, "password", PASSWORD), null)
                .andExpect(jsonPath("$.code").value(20004));
    }

    // ---------- API-AUTH-09 管理员登录 ----------

    @Test
    void adminLoginReturnsRoleAndRejectsUsers() throws Exception {
        String admin = uniqueName("content");
        insertAccount(admin, Role.CONTENT_ADMIN);
        postJson("/api/v1/admin/auth/login", Map.of("username", admin, "password", PASSWORD), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("CONTENT_ADMIN"))
                .andExpect(jsonPath("$.data.username").value(admin))
                .andExpect(jsonPath("$.data.nickname").doesNotExist());
        postJson("/api/v1/admin/auth/login", Map.of("username", admin), null)
                .andExpect(jsonPath("$.code").value(10001));
        String user = uniqueName("notadmin");
        registerUser(user);
        postJson("/api/v1/admin/auth/login", Map.of("username", user, "password", PASSWORD), null)
                .andExpect(jsonPath("$.code").value(20009));
    }

    // ---------- API-AUTH-04 退出 ----------

    @Test
    void logoutDeletesTokenAndIsIdempotent() throws Exception {
        String token = registerUser(uniqueName("logout"));
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        mvc.perform(get("/api/v1/auth/security").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.code").value(0));
        mvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(20001));
    }

    // ---------- API-AUTH-05 安全状态 ----------

    @Test
    void securityShowsLoginMethodsOnlyToUsers() throws Exception {
        String name = uniqueName("sec");
        String token = registerUser(name);
        mvc.perform(get("/api/v1/auth/security").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.username").value(name))
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.wechatBound").value(false));
        mvc.perform(get("/api/v1/auth/security")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/security").header("Authorization", bearer(adminToken(Role.SYSTEM_ADMIN))))
                .andExpect(status().isForbidden());
    }

    // ---------- API-AUTH-06 补设或修改账密 ----------

    @Test
    void changePasswordRevokesAllSessions() throws Exception {
        String name = uniqueName("pwd");
        String token = registerUser(name);
        mvc.perform(put("/api/v1/auth/credentials").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("oldPassword", "Wrong2026x", "newPassword", "Newpass2026"))))
                .andExpect(jsonPath("$.code").value(20008));
        mvc.perform(put("/api/v1/auth/credentials").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("oldPassword", PASSWORD, "newPassword", "short"))))
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(put("/api/v1/auth/credentials").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("oldPassword", PASSWORD, "newPassword", "Newpass2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(name))
                .andExpect(jsonPath("$.data.passwordSet").value(true));
        mvc.perform(get("/api/v1/auth/security").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
        postJson("/api/v1/auth/login", Map.of("username", name, "password", "Newpass2026"), null)
                .andExpect(jsonPath("$.code").value(0));
        mvc.perform(put("/api/v1/auth/credentials").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("newPassword", "Newpass2026"))))
                .andExpect(status().isUnauthorized());
    }

    // ---------- API-AUTH-02 微信登录 ----------

    @Test
    void wechatLoginCreatesPasswordlessAccountOnce() throws Exception {
        String openId = uniqueName("openid");
        wechatReturns(openId);
        postJson("/api/v1/auth/wechat-login", Map.of("jsCode", "code-1"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.newAccount").value(true))
                .andExpect(jsonPath("$.data.needSetPassword").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
        postJson("/api/v1/auth/wechat-login", Map.of("jsCode", "code-2"), null)
                .andExpect(jsonPath("$.data.newAccount").value(false));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM user_account WHERE open_id = ?", Integer.class, openId))
                .isEqualTo(1);
        postJson("/api/v1/auth/wechat-login", Map.of(), null)
                .andExpect(jsonPath("$.code").value(10001));
    }

    @Test
    void firstWechatLoginCanSubscribeWithoutRebinding() throws Exception {
        wechatReturns(uniqueName("openid"));
        String token = data(postJson("/api/v1/auth/wechat-login", Map.of("jsCode", "first"), null))
                .get("token").asText();
        postJson("/api/v1/notify/subscriptions",
                Map.of("templateId", "EXPIRY_REMINDER", "requestId", "first-grant", "accepted", true), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));
    }

    @Test
    void wechatOutageReturns90001() throws Exception {
        when(wechatGateway.exchangeCode(anyString())).thenThrow(new BizException(ErrorCode.WECHAT_UNAVAILABLE));
        postJson("/api/v1/auth/wechat-login", Map.of("jsCode", "code"), null)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(90001));
    }

    @Test
    void wechatUserSetsCredentialsThenCanUnbind() throws Exception {
        wechatReturns(uniqueName("openid"));
        String token = data(postJson("/api/v1/auth/wechat-login", Map.of("jsCode", "c"), null)).get("token").asText();
        // 未设密码不能解绑
        mvc.perform(delete("/api/v1/auth/wechat-binding").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.code").value(20007));
        // 首次补设须带登录名
        mvc.perform(put("/api/v1/auth/credentials").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("newPassword", "Newpass2026"))))
                .andExpect(jsonPath("$.code").value(10001));
        String name = uniqueName("wx");
        mvc.perform(put("/api/v1/auth/credentials").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", name, "newPassword", "Newpass2026"))))
                .andExpect(jsonPath("$.data.username").value(name));
        String newToken = data(postJson("/api/v1/auth/login", Map.of("username", name, "password", "Newpass2026"), null))
                .get("token").asText();
        mvc.perform(delete("/api/v1/auth/wechat-binding").header("Authorization", bearer(newToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wechatBound").value(false));
        mvc.perform(delete("/api/v1/auth/wechat-binding")).andExpect(status().isUnauthorized());
    }

    // ---------- API-AUTH-07 绑定微信 ----------

    @Test
    void bindWechatRejectsOpenIdOwnedByAnotherAccount() throws Exception {
        String openId = uniqueName("openid");
        wechatReturns(openId);
        postJson("/api/v1/auth/wechat-login", Map.of("jsCode", "c"), null);
        String token = registerUser(uniqueName("bind"));
        postJson("/api/v1/auth/wechat-binding", Map.of("jsCode", "c"), token)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(20005));

        wechatReturns(uniqueName("openid"));
        postJson("/api/v1/auth/wechat-binding", Map.of("jsCode", "c"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wechatBound").value(true));
        postJson("/api/v1/auth/wechat-binding", Map.of(), token)
                .andExpect(jsonPath("$.code").value(10001));
        postJson("/api/v1/auth/wechat-binding", Map.of("jsCode", "c"), null)
                .andExpect(status().isUnauthorized());
    }
}
