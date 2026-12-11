package cn.freshchef.integration.infrastructure;

import cn.freshchef.integration.api.LlmGateway;
import cn.freshchef.integration.api.LlmRequest;
import cn.freshchef.integration.api.LlmResult;
import cn.freshchef.integration.api.QuotaTicket;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 大模型网关实现（概要设计 5.3，Iteration 2）：兼容 OpenAI Chat Completions 协议，8 秒端到端超时。
 * 超时、HTTP 错误或输出结构非法时返回 success=false，由调用方退还额度并降级。
 */
public class LlmGatewayImpl implements LlmGateway {

    private static final String SYSTEM_PROMPT = "你是鲜厨管家的结构化输出助手，只返回合法 JSON，不输出解释文字。";

    private final RestClient client;
    private final String model;
    private final String apiKey;

    public LlmGatewayImpl(RestClient client, String model, String apiKey) {
        this.client = client;
        this.model = model;
        this.apiKey = apiKey;
    }

    @Override
    public LlmResult execute(LlmRequest request, QuotaTicket ticket) {
        if (request == null) {
            return failed();
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("messages", List.of(
                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                    userMessage(request)));
            body.put("response_format", Map.of("type", "json_object"));
            body.put("temperature", 0);

            RestClient.RequestBodySpec spec = client.post()
                    .uri("/v1/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON);
            if (apiKey != null && !apiKey.isBlank()) {
                spec.header("Authorization", "Bearer " + apiKey);
            }
            JsonNode root = spec.body(body).retrieve().body(JsonNode.class);
            JsonNode contentNode = root == null ? null
                    : root.path("choices").path(0).path("message").path("content");
            String content = contentNode == null || contentNode.isMissingNode() || contentNode.isNull()
                    ? null : contentNode.asText();
            if (content == null || content.isBlank()) {
                return failed();
            }
            LlmResult result = new LlmResult();
            result.setSuccess(true);
            result.setContent(content);
            return result;
        } catch (RestClientException e) {
            return failed();
        }
    }

    private static Map<String, Object> userMessage(LlmRequest request) {
        if (request.getKind() == LlmRequest.Kind.RECEIPT && request.getImageBase64() != null) {
            List<Map<String, Object>> parts = new ArrayList<>();
            if (request.getUserContent() != null) {
                parts.add(Map.of("type", "text", "text", request.getUserContent()));
            }
            parts.add(Map.of("type", "image_url", "image_url",
                    Map.of("url", "data:image/jpeg;base64," + request.getImageBase64())));
            return Map.of("role", "user", "content", parts);
        }
        return Map.of("role", "user", "content",
                request.getUserContent() == null ? "" : request.getUserContent());
    }

    private static LlmResult failed() {
        LlmResult result = new LlmResult();
        result.setSuccess(false);
        return result;
    }
}
