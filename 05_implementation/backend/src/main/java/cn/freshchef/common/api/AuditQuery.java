package cn.freshchef.common.api;

import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

/** 审计查询条件（API-SYS-10）：时间范围跨度不超过 90 天，缺省为最近 90 天。 */
@Getter
@Setter
public class AuditQuery extends PageQuery {

    private String traceId;

    private Long operatorId;

    private String action;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime to;
}
