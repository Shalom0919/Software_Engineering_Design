package cn.freshchef;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.support.WebTestBase;
import org.junit.jupiter.api.Test;

/**
 * 基础请求链路：统一响应、traceId、未登录 401、无效令牌 401、匿名接口放行、未知路径 404。
 */
class SkeletonWebTest extends WebTestBase {

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/v1/inventory/foods"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(20001))
                .andExpect(jsonPath("$.traceId").exists())
                .andExpect(header().exists("X-Trace-Id"));
    }

    @Test
    void invalidTokenIsNeverTreatedAsGuest() throws Exception {
        mvc.perform(get("/api/v1/recipe/recipes").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(20001));
    }

    @Test
    void anonymousEndpointIsReachable() throws Exception {
        mvc.perform(get("/api/v1/recipe/recipes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void unknownPathReturns404WithBusinessCode() throws Exception {
        mvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }
}
