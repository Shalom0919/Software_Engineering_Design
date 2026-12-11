package cn.freshchef.recipe.api;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 本地临期加权匹配候选视图（API-RCP-05）。 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MatchView {

    private Long recipeId;
    private String title;
    private String coverUrl;
    private Integer cookTimeMinutes;
    private BigDecimal score;
    private BigDecimal hitRate;
    private List<String> urgentHits;
    private List<String> missing;

    /** 匹配模式（ALL / PARTIAL），供控制器外层封装返回，不序列化在单项中。 */
    @JsonIgnore
    private String matchMode;
}
