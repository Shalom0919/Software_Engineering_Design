package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.FileStore;
import cn.freshchef.integration.api.BillGateway;
import cn.freshchef.integration.api.LlmGateway;
import cn.freshchef.integration.api.WechatGateway;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** 外部网关装配：按 freshchef.gateway 配置为每个上游建立带超时的 RestClient。 */
@Configuration
public class GatewayConfig {

    @Bean
    public WechatGateway wechatGateway(RestClient.Builder builder,
                                       @Value("${freshchef.gateway.base-url}") String baseUrl,
                                       @Value("${freshchef.gateway.wechat-timeout-ms:3000}") int timeoutMs,
                                       @Value("${freshchef.wechat.app-id:mock-appid}") String appId,
                                       @Value("${freshchef.wechat.app-secret:mock-secret}") String appSecret,
                                       @Value("${freshchef.wechat.subscribe-page:pages/fridge/index}") String subscribePage) {
        return new WechatGatewayImpl(client(builder, baseUrl, timeoutMs), appId, appSecret, subscribePage);
    }

    @Bean
    public BillGateway billGateway(RestClient.Builder builder,
                                   @Value("${freshchef.gateway.base-url}") String baseUrl,
                                   @Value("${freshchef.gateway.bill-timeout-ms:3000}") int timeoutMs) {
        return new BillGatewayImpl(client(builder, baseUrl, timeoutMs));
    }

    @Bean
    public LlmGateway llmGateway(RestClient.Builder builder,
                                 @Value("${freshchef.gateway.base-url}") String baseUrl,
                                 @Value("${freshchef.gateway.llm-timeout-ms:8000}") int timeoutMs,
                                 @Value("${freshchef.gateway.llm-model:mock}") String model,
                                 @Value("${LLM_API_KEY:}") String apiKey) {
        return new LlmGatewayImpl(client(builder, baseUrl, timeoutMs), model, apiKey);
    }

    @Bean
    public FileStore fileStore(RestClient.Builder builder,
                               @Value("${freshchef.gateway.base-url}") String baseUrl,
                               @Value("${freshchef.gateway.storage-timeout-ms:10000}") int timeoutMs) {
        return new CosFileStore(client(builder, baseUrl, timeoutMs), baseUrl);
    }

    private static RestClient client(RestClient.Builder builder, String baseUrl, int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        return builder.baseUrl(baseUrl).requestFactory(factory).build();
    }
}
