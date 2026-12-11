package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.PushResult;
import cn.freshchef.integration.api.WechatGateway;
import cn.freshchef.integration.api.WechatIdentity;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 微信网关实现（概要设计 5.1）：code2session 与订阅消息。
 * 默认指向 WireMock（freshchef.gateway.base-url），真实上线时覆盖 base-url 与密钥即可，不改业务代码。
 */
@Component
public class WechatGatewayImpl implements WechatGateway {

    private static final int SUBSCRIBE_REJECTED = 43101;
    private static final int SUBSCRIBE_NOT_FOLLOWED = 43004;
    private static final int TOKEN_INVALID = 40001;
    private static final int TOKEN_EXPIRED = 42001;

    private final RestClient client;
    private final String appId;
    private final String appSecret;
    private final String subscribePage;

    private volatile String accessToken;
    private volatile Instant tokenExpiresAt = Instant.EPOCH;

    public WechatGatewayImpl(RestClient.Builder builder,
                             @Value("${freshchef.gateway.base-url}") String baseUrl,
                             @Value("${freshchef.gateway.wechat-timeout-ms:3000}") int timeoutMs,
                             @Value("${freshchef.wechat.app-id:mock-appid}") String appId,
                             @Value("${freshchef.wechat.app-secret:mock-secret}") String appSecret,
                             @Value("${freshchef.wechat.subscribe-page:pages/fridge/index}") String subscribePage) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.client = builder.baseUrl(baseUrl).requestFactory(factory).build();
        this.appId = appId;
        this.appSecret = appSecret;
        this.subscribePage = subscribePage;
    }

    @Override
    public WechatIdentity exchangeCode(String code) {
        JsonNode body;
        try {
            body = client.get()
                    .uri(b -> b.path("/sns/jscode2session")
                            .queryParam("appid", appId)
                            .queryParam("secret", appSecret)
                            .queryParam("js_code", code)
                            .queryParam("grant_type", "authorization_code")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw new BizException(ErrorCode.WECHAT_UNAVAILABLE);
        }
        if (body == null || !body.hasNonNull("openid")) {
            throw new BizException(ErrorCode.WECHAT_UNAVAILABLE);
        }
        WechatIdentity identity = new WechatIdentity();
        identity.setOpenId(body.get("openid").asText());
        return identity;
    }

    @Override
    public PushResult sendSubscribe(String openId, String templateId, Map<String, String> data) {
        try {
            JsonNode result = send(openId, templateId, data, accessToken());
            int errcode = result.path("errcode").asInt(0);
            if (errcode == TOKEN_INVALID || errcode == TOKEN_EXPIRED) {
                invalidateToken();
                result = send(openId, templateId, data, accessToken());
                errcode = result.path("errcode").asInt(0);
            }
            if (errcode == 0) {
                return PushResult.SUCCESS;
            }
            if (errcode == SUBSCRIBE_REJECTED || errcode == SUBSCRIBE_NOT_FOLLOWED) {
                return PushResult.NO_QUOTA;
            }
            return PushResult.FAILED;
        } catch (RestClientException e) {
            return PushResult.FAILED;
        }
    }

    private JsonNode send(String openId, String templateId, Map<String, String> data, String token) {
        Map<String, Object> templateData = new LinkedHashMap<>();
        data.forEach((key, value) -> templateData.put(key, Map.of("value", value)));
        Map<String, Object> body = Map.of(
                "touser", openId,
                "template_id", templateId,
                "page", subscribePage,
                "data", templateData,
                "miniprogram_state", "developer");
        return client.post()
                .uri(b -> b.path("/cgi-bin/message/subscribe/send")
                        .queryParam("access_token", token)
                        .build())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
    }

    private String accessToken() {
        String cached = accessToken;
        if (cached != null && Instant.now().isBefore(tokenExpiresAt)) {
            return cached;
        }
        JsonNode body;
        try {
            body = client.get()
                    .uri(b -> b.path("/cgi-bin/token")
                            .queryParam("grant_type", "client_credential")
                            .queryParam("appid", appId)
                            .queryParam("secret", appSecret)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw new BizException(ErrorCode.WECHAT_UNAVAILABLE);
        }
        if (body == null || !body.hasNonNull("access_token")) {
            throw new BizException(ErrorCode.WECHAT_UNAVAILABLE);
        }
        accessToken = body.get("access_token").asText();
        long expiresIn = body.path("expires_in").asLong(7200);
        tokenExpiresAt = Instant.now().plusSeconds(Math.max(60, expiresIn - 300));
        return accessToken;
    }

    private void invalidateToken() {
        accessToken = null;
        tokenExpiresAt = Instant.EPOCH;
    }
}
