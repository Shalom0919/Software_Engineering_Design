package cn.freshchef.expiry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.domain.Role;
import cn.freshchef.expiry.api.ExpiryService;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** API-EXP-01 临期预警汇总及 J1 迁移、J2 提醒、启动补偿测试。 */
class ExpiryApiTest extends WebTestBase {

    @Autowired
    private ExpiryService expiryService;

    @Autowired
    private Clock clock;

    @Test
    void summarizeGroupsFoodsAndIntegratesWithJ2Notice() throws Exception {
        String user = uniqueName("expsum");
        String token = registerUser(user);
        long userId = userIdOf(user);
        LocalDate today = LocalDate.now(clock);

        // 入库：1 项 URGENT（明天到期）、1 项 NEAR（3 天后到期）、1 项 OVERDUE（昨天到期）
        postJson("/api/v1/inventory/foods", Map.of(
                "name", "牛奶", "category", "EGG_DAIRY", "quantity", "500", "unit", "ml",
                "storageZone", "FRIDGE", "purchaseDate", today.minusDays(2).toString(),
                "expireDate", today.plusDays(1).toString()
        ), token).andExpect(status().isOk());

        postJson("/api/v1/inventory/foods", Map.of(
                "name", "青菜", "category", "VEGETABLE", "quantity", "300", "unit", "g",
                "storageZone", "FRIDGE", "purchaseDate", today.minusDays(1).toString(),
                "expireDate", today.plusDays(3).toString()
        ), token).andExpect(status().isOk());

        postJson("/api/v1/inventory/foods", Map.of(
                "name", "酸奶", "category", "EGG_DAIRY", "quantity", "200", "unit", "ml",
                "storageZone", "FRIDGE", "purchaseDate", today.minusDays(5).toString(),
                "expireDate", today.minusDays(1).toString()
        ), token).andExpect(status().isOk());

        // J2 运行前，unreadExpiryNotice 为 false
        mvc.perform(get("/api/v1/expiry/summary").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.urgentCount").value(1))
                .andExpect(jsonPath("$.data.nearCount").value(1))
                .andExpect(jsonPath("$.data.overdueCount").value(1))
                .andExpect(jsonPath("$.data.urgentItems[0].name").value("牛奶"))
                .andExpect(jsonPath("$.data.nearItems[0].name").value("青菜"))
                .andExpect(jsonPath("$.data.overdueItems[0].name").value("酸奶"))
                .andExpect(jsonPath("$.data.overdueItems[0].overdueDays").value(1))
                .andExpect(jsonPath("$.data.unreadExpiryNotice").value(false));

        // 触发 J2（默认提醒时间 09:00），重复触发不会产生重复通知
        expiryService.remindDue(LocalDateTime.of(today, LocalTime.of(9, 0)));
        expiryService.remindDue(LocalDateTime.of(today, LocalTime.of(9, 1)));

        mvc.perform(get("/api/v1/expiry/summary").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadExpiryNotice").value(true));

        JsonNode ntfList = data(mvc.perform(get("/api/v1/notify/notifications")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1)));
        long ntfId = ntfList.get("list").get(0).get("id").asLong();

        // 标记通知已读后，unreadExpiryNotice 恢复为 false
        mvc.perform(put("/api/v1/notify/notifications/" + ntfId + "/read")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/expiry/summary").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadExpiryNotice").value(false));

        Integer pushCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM push_log WHERE user_id = ? AND business_date = ?",
                Integer.class, userId, today);
        assertThat(pushCount).isEqualTo(1);
    }

    @Test
    void migrateDayAndRecoverAreIdempotent() throws Exception {
        String user = uniqueName("exprec");
        String token = registerUser(user);
        LocalDate today = LocalDate.now(clock);
        LocalDate futureDay = today.plusDays(40);

        postJson("/api/v1/inventory/foods", Map.of(
                "name", "鸡胸肉", "category", "MEAT", "quantity", "500", "unit", "g",
                "storageZone", "FREEZER", "purchaseDate", today.toString(),
                "expireDate", futureDay.plusDays(2).toString()
        ), token).andExpect(status().isOk());

        // 启动补偿对 futureDay 跑 J1 与 J2，job_run_log 只记 1 条 SUCCESS
        expiryService.recover(LocalDateTime.of(futureDay, LocalTime.of(10, 0)));
        expiryService.migrateDay(futureDay);

        String status = jdbc.queryForObject(
                "SELECT status FROM job_run_log WHERE job_key = 'J1' AND business_date = ?",
                String.class, futureDay);
        Integer attempt = jdbc.queryForObject(
                "SELECT attempt FROM job_run_log WHERE job_key = 'J1' AND business_date = ?",
                Integer.class, futureDay);
        assertThat(status).isEqualTo("SUCCESS");
        assertThat(attempt).isEqualTo(1);

        // 冻肉距离 futureDay 剩 2 天（<= freezerUrgentDays=3），已迁移为 URGENT 并收到临期站内通知
        mvc.perform(get("/api/v1/expiry/summary").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.urgentCount").value(1));
    }

    @Test
    void remindDueRechecksDatesBeforeMidnightMigration() throws Exception {
        String user = uniqueName("expdue");
        String token = registerUser(user);
        long userId = userIdOf(user);
        LocalDate today = LocalDate.now(clock);
        jdbc.update("UPDATE user_profile SET reminder_time = ? WHERE user_id = ?", LocalTime.MIDNIGHT, userId);
        postJson("/api/v1/inventory/foods", Map.of(
                "name", "牛奶", "category", "EGG_DAIRY", "quantity", "500", "unit", "ml",
                "storageZone", "FRIDGE", "purchaseDate", today.toString(),
                "expireDate", today.plusDays(2).toString()
        ), token).andExpect(status().isOk());

        LocalDate tomorrow = today.plusDays(1);
        expiryService.remindDue(tomorrow.atTime(0, 1));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM push_log WHERE user_id = ? AND business_date = ?",
                Integer.class, userId, tomorrow)).isOne();
    }

    @Test
    void expirySummaryRequiresUserLogin() throws Exception {
        mvc.perform(get("/api/v1/expiry/summary")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/expiry/summary")
                        .header("Authorization", bearer(adminToken(Role.CONTENT_ADMIN))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
    }

    private long userIdOf(String username) {
        return jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, username);
    }
}
