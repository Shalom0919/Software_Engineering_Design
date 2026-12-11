package cn.freshchef.preentry.api;

import cn.freshchef.common.domain.PreEntrySource;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 批次摘要（API-PRE-07 list 元素）。 */
@Getter
@Setter
public class BatchSummary {

    private Long batchId;
    private PreEntrySource source;
    private Integer itemCount;
    private Integer reviewCount;
    private Boolean totalWarning;
    private LocalDateTime createdAt;
    private LocalDateTime confirmedAt;
}
