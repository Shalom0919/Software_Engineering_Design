package cn.freshchef.notify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.DomainEventPublisher;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.PushResult;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.event.RecipientBound;
import cn.freshchef.integration.api.WechatGateway;
import cn.freshchef.notify.api.ExpiryMessage;
import cn.freshchef.notify.api.NotificationService;
import cn.freshchef.notify.api.ResultMessage;
import cn.freshchef.notify.application.NotificationServiceImpl;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

/** API-NTF-01～04、事件监听、每日临期推送去重与越权测试。 */
class NotifyApiTest extends WebTestBase {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private DomainEventPublisher events;

    @MockBean
    private WechatGateway wechatGateway;

    @Test
    void notificationsListMarkReadAndDeduplication() throws Exception {
        String userA = uniqueName("ntfa");
        String tokenA = registerUser(userA);
        long userIdA = userIdOf(userA);
        String tokenB = registerUser(uniqueName("ntfb"));

        // 每日临期推送与业务键去重
        LocalDate day = LocalDate.of(2026, 12, 11);
        notificationService.notifyExpiry(new ExpiryMessage(userIdA, day, 2, List.of("番茄", "牛奶")));
        notificationService.notifyExpiry(new ExpiryMessage(userIdA, day, 2, List.of("番茄", "牛奶")));
        notificationService.saveResult(new ResultMessage(userIdA, "AUDIT:10:1", "投稿已通过", "您的菜谱已发布"));
        notificationService.saveResult(new ResultMessage(userIdA, "AUDIT:10:1", "投稿已通过", "重复应忽略"));

        JsonNode page = data(mvc.perform(get("/api/v1/notify/notifications")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.unreadCount").value(2)));
        long firstId = page.get("list").get(0).get("id").asLong();

        // API-NTF-02 标记已读与幂等重放
        mvc.perform(put("/api/v1/notify/notifications/" + firstId + "/read")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(1));
        mvc.perform(put("/api/v1/notify/notifications/" + firstId + "/read")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(1));

        // unreadOnly=true 只返回未读项
        mvc.perform(get("/api/v1/notify/notifications").param("unreadOnly", "true")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].read").value(false));

        // 越权标记他人通知 -> 404 / 10002
        mvc.perform(put("/api/v1/notify/notifications/" + firstId + "/read")
                        .header("Authorization", bearer(tokenB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }

    @Test
    void subscriptionGrantAndRecipientBoundLifecycle() throws Exception {
        String user = uniqueName("ntfsub");
        String token = registerUser(user);
        long userId = userIdOf(user);

        // 未绑定微信查询返回 0，登记返回 60001
        mvc.perform(get("/api/v1/notify/subscriptions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateId").value(NotificationServiceImpl.EXPIRY_TEMPLATE_ID))
                .andExpect(jsonPath("$.data.remainingCount").value(0));

        postJson("/api/v1/notify/subscriptions", Map.of(
                "requestId", "grant-0",
                "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID,
                "accepted", true
        ), token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(60001));

        // 发布绑定事件后可登记授权；同 requestId 幂等；accepted=false 不加次数
        events.publish(new RecipientBound(userId, "openid_ntf_" + userId));

        postJson("/api/v1/notify/subscriptions", Map.of(
                "requestId", "grant-1",
                "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID,
                "accepted", true
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));

        postJson("/api/v1/notify/subscriptions", Map.of(
                "requestId", "grant-1",
                "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID,
                "accepted", true
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));

        postJson("/api/v1/notify/subscriptions", Map.of(
                "requestId", "grant-2",
                "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID,
                "accepted", false
        ), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));

        // 推送失败重试 2 次后不扣减授权次数且转站内通知
        when(wechatGateway.sendSubscribe(anyString(), anyString(), anyMap())).thenReturn(PushResult.FAILED);
        notificationService.notifyExpiry(new ExpiryMessage(userId, LocalDate.of(2026, 12, 12), 1, List.of("鸡蛋")));
        mvc.perform(get("/api/v1/notify/subscriptions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));
        mvc.perform(get("/api/v1/notify/notifications").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
        Map<String, Object> failLog = jdbc.queryForMap(
                "SELECT result, attempts FROM push_log WHERE user_id = ? AND business_date = ?",
                userId, LocalDate.of(2026, 12, 12));
        assertThat(failLog.get("result")).isEqualTo("FAILED");
        assertThat(((Number) failLog.get("attempts")).intValue()).isEqualTo(3);

        // 解绑事件清零授权次数且再次登记返回 60001
        events.publish(new RecipientBound(userId, null));
        mvc.perform(get("/api/v1/notify/subscriptions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(0));
        postJson("/api/v1/notify/subscriptions", Map.of(
                "requestId", "grant-3",
                "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID,
                "accepted", true
        ), token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(60001));

        Integer pushCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM push_log WHERE user_id = ?", Integer.class, userId);
        assertThat(pushCount).isEqualTo(1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void wechatSubscribePushSuccessRetryAndRejectFallback() throws Exception {
        String user = uniqueName("ntfwx");
        String token = registerUser(user);
        long userId = userIdOf(user);
        String openId = "openid_wx_" + userId;
        events.publish(new RecipientBound(userId, openId));
        for (int i = 1; i <= 2; i++) {
            postJson("/api/v1/notify/subscriptions", Map.of(
                    "requestId", "wx-grant-" + i,
                    "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID,
                    "accepted", true
            ), token).andExpect(status().isOk());
        }

        // 1. 首次即推送成功：扣减 1 次、不写站内兜底、同日重复调用不再外发
        LocalDate day1 = LocalDate.of(2026, 12, 13);
        when(wechatGateway.sendSubscribe(eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), anyMap()))
                .thenReturn(PushResult.SUCCESS);
        notificationService.notifyExpiry(new ExpiryMessage(userId, day1, 3, List.of("西兰花", "牛奶", "鸡蛋")));
        notificationService.notifyExpiry(new ExpiryMessage(userId, day1, 3, List.of("西兰花", "牛奶", "鸡蛋")));

        ArgumentCaptor<Map<String, String>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(wechatGateway, times(1)).sendSubscribe(
                eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), dataCaptor.capture());
        assertThat(dataCaptor.getValue().get("thing1")).isEqualTo("西兰花等 3 项");
        assertThat(dataCaptor.getValue().get("date2")).isEqualTo("2026-12-13");
        mvc.perform(get("/api/v1/notify/subscriptions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));
        mvc.perform(get("/api/v1/notify/notifications").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        Map<String, Object> day1Log = jdbc.queryForMap(
                "SELECT result, attempts FROM push_log WHERE user_id = ? AND business_date = ?", userId, day1);
        assertThat(day1Log.get("result")).isEqualTo("SUCCESS");
        assertThat(((Number) day1Log.get("attempts")).intValue()).isEqualTo(1);

        // 2. 首次失败、第 2 次重试成功：扣减剩余 1 次，记录 attempts=2，不写站内兜底
        clearInvocations(wechatGateway);
        LocalDate day2 = LocalDate.of(2026, 12, 14);
        when(wechatGateway.sendSubscribe(eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), anyMap()))
                .thenReturn(PushResult.FAILED, PushResult.SUCCESS);
        notificationService.notifyExpiry(new ExpiryMessage(userId, day2, 1, List.of("牛奶")));
        verify(wechatGateway, times(2)).sendSubscribe(
                eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), anyMap());
        mvc.perform(get("/api/v1/notify/subscriptions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(0));
        mvc.perform(get("/api/v1/notify/notifications").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        Map<String, Object> day2Log = jdbc.queryForMap(
                "SELECT result, attempts FROM push_log WHERE user_id = ? AND business_date = ?", userId, day2);
        assertThat(day2Log.get("result")).isEqualTo("SUCCESS");
        assertThat(((Number) day2Log.get("attempts")).intValue()).isEqualTo(2);

        // 3. 微信返回拒收 NO_QUOTA：不重试、不扣次数、转站内
        postJson("/api/v1/notify/subscriptions", Map.of(
                "requestId", "wx-grant-3",
                "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID,
                "accepted", true
        ), token).andExpect(status().isOk());
        clearInvocations(wechatGateway);
        LocalDate day3 = LocalDate.of(2026, 12, 15);
        when(wechatGateway.sendSubscribe(eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), anyMap()))
                .thenReturn(PushResult.NO_QUOTA);
        notificationService.notifyExpiry(new ExpiryMessage(userId, day3, 1, List.of("酸奶")));
        verify(wechatGateway, times(1)).sendSubscribe(
                eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), anyMap());
        mvc.perform(get("/api/v1/notify/subscriptions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));
        mvc.perform(get("/api/v1/notify/notifications").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
        Map<String, Object> day3Log = jdbc.queryForMap(
                "SELECT result, attempts FROM push_log WHERE user_id = ? AND business_date = ?", userId, day3);
        assertThat(day3Log.get("result")).isEqualTo("NO_QUOTA");
        assertThat(((Number) day3Log.get("attempts")).intValue()).isEqualTo(1);

        // 4. 网关异常（如取 token 失败）：重试 2 次后记 FAILED、不扣次数、转站内
        clearInvocations(wechatGateway);
        LocalDate day4 = LocalDate.of(2026, 12, 16);
        when(wechatGateway.sendSubscribe(eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), anyMap()))
                .thenThrow(new BizException(ErrorCode.WECHAT_UNAVAILABLE));
        notificationService.notifyExpiry(new ExpiryMessage(userId, day4, 1, List.of("草莓")));
        verify(wechatGateway, times(3)).sendSubscribe(
                eq(openId), eq(NotificationServiceImpl.EXPIRY_TEMPLATE_ID), anyMap());
        mvc.perform(get("/api/v1/notify/subscriptions").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCount").value(1));
        mvc.perform(get("/api/v1/notify/notifications").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
        Map<String, Object> day4Log = jdbc.queryForMap(
                "SELECT result, attempts FROM push_log WHERE user_id = ? AND business_date = ?", userId, day4);
        assertThat(day4Log.get("result")).isEqualTo("FAILED");
        assertThat(((Number) day4Log.get("attempts")).intValue()).isEqualTo(3);
    }

    @Test
    void notifyValidatesAuthAndParameters() throws Exception {
        String token = registerUser(uniqueName("ntfval"));
        mvc.perform(get("/api/v1/notify/notifications")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/notify/subscriptions")
                        .header("Authorization", bearer(adminToken(Role.SYSTEM_ADMIN))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
        postJson("/api/v1/notify/subscriptions", Map.of(
                "requestId", "",
                "templateId", NotificationServiceImpl.EXPIRY_TEMPLATE_ID
        ), token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
    }

    private long userIdOf(String username) {
        return jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, username);
    }
}
