package cn.freshchef.common.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;

/** 审计记录（API-SYS-10）；前后值为脱敏后的 JSON 对象。 */
public record AuditView(Long id, Long operatorId, String traceId, String action, String target,
                        JsonNode beforeValue, JsonNode afterValue, String result, LocalDateTime occurredAt) {
}
