package cn.freshchef.common.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.AuditCommand;
import cn.freshchef.common.api.AuditQuery;
import cn.freshchef.common.api.AuditView;
import cn.freshchef.common.api.AuditWriter;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.config.ClockConfig;
import cn.freshchef.common.domain.AuditLog;
import cn.freshchef.common.infrastructure.AuditLogMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

/** 审计：只追加与只读查询（详细设计 6.10，U11）。 */
@Service
public class AuditWriterImpl implements AuditWriter {

    /** 前后值里出现这些键时整项去掉，不写入审计。 */
    private static final Set<String> SECRET_KEYS =
            Set.of("password", "passwordHash", "oldPassword", "newPassword", "openId", "token");

    private static final Duration MAX_RANGE = Duration.ofDays(90);

    private final AuditLogMapper mapper;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AuditWriterImpl(AuditLogMapper mapper, ObjectMapper objectMapper, Clock clock) {
        this.mapper = mapper;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void appendAudit(AuditCommand cmd) {
        AuditLog row = new AuditLog();
        row.setOperatorId(cmd.operatorId());
        String traceId = MDC.get(ApiResponse.TRACE_KEY);
        row.setTraceId(traceId == null ? "-" : traceId);
        row.setAction(cmd.action());
        row.setTarget(cmd.target());
        row.setBeforeValue(toMaskedJson(cmd.beforeValue()));
        row.setAfterValue(toMaskedJson(cmd.afterValue()));
        row.setResult(cmd.success() ? "SUCCESS" : "FAIL");
        row.setOccurredAt(LocalDateTime.now(clock));
        mapper.insert(row);
    }

    @Override
    public Page<AuditView> queryAudit(AuditQuery query) {
        LocalDateTime to = query.getTo() == null ? LocalDateTime.now(clock)
                : query.getTo().atZoneSameInstant(ClockConfig.ZONE).toLocalDateTime();
        LocalDateTime from = query.getFrom() == null ? to.minus(MAX_RANGE)
                : query.getFrom().atZoneSameInstant(ClockConfig.ZONE).toLocalDateTime();
        if (from.isAfter(to) || Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "时间范围跨度不能超过 90 天");
        }
        LambdaQueryWrapper<AuditLog> wrapper = new LambdaQueryWrapper<AuditLog>()
                .eq(query.getTraceId() != null, AuditLog::getTraceId, query.getTraceId())
                .eq(query.getOperatorId() != null, AuditLog::getOperatorId, query.getOperatorId())
                .eq(query.getAction() != null, AuditLog::getAction, query.getAction())
                .between(AuditLog::getOccurredAt, from, to)
                .orderByDesc(AuditLog::getId);
        var page = mapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(query.getPage(), query.getSize()),
                wrapper);
        List<AuditView> list = page.getRecords().stream()
                .map(r -> new AuditView(r.getId(), r.getOperatorId(), r.getTraceId(), r.getAction(), r.getTarget(),
                        readJson(r.getBeforeValue()), readJson(r.getAfterValue()), r.getResult(), r.getOccurredAt()))
                .toList();
        return Page.of(list, page.getTotal());
    }

    private String toMaskedJson(Object value) {
        if (value == null) {
            return null;
        }
        JsonNode node = objectMapper.valueToTree(value);
        if (node instanceof ObjectNode obj) {
            obj.remove(SECRET_KEYS);
        }
        return node.toString();
    }

    private JsonNode readJson(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            return objectMapper.getNodeFactory().textNode(json);
        }
    }
}
