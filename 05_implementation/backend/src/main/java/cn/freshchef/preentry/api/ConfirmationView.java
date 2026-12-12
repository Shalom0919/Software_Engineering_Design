package cn.freshchef.preentry.api;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 批次确认结果（API-PRE-04）：同一批次重试返回原结果。 */
@Getter
@Setter
public class ConfirmationView {

    private Long batchId;
    private LocalDateTime confirmedAt;
    private Integer foodCount;
    private Integer nonFoodCount;
    private List<Long> foodIds;
    private List<Long> expenseIds;
}
