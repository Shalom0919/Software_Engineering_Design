package cn.freshchef.recipe.api;

import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 本地临期加权匹配查询条件（API-RCP-05）。 */
@Getter
@Setter
public class MatchQuery {

    /** 所选在库食材编号；为空时使用全部有效库存。 */
    private List<Long> foodIds;

    /** 最长烹饪时长（分钟），可空。 */
    @Min(1)
    private Integer maxMinutes;
}
