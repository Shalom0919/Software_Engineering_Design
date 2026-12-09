package cn.freshchef;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 骨架阶段的请求链路：统一响应、traceId、未登录 401、无效令牌 401、匿名接口放行、未实现接口 501。
 * 各模块实现后，这里的 501 断言会被各自的接口测试取代。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:freshchef_web;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureMockMvc
class SkeletonWebTest {

    @Autowired
    private MockMvc mvc;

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
    void anonymousEndpointIsReachableAndReportsNotImplemented() throws Exception {
        mvc.perform(post("/api/v1/auth/login"))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.code").value(50100));
        mvc.perform(get("/api/v1/recipe/recipes"))
                .andExpect(status().isNotImplemented());
    }

    @Test
    void unknownPathReturns404WithBusinessCode() throws Exception {
        mvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }
}
