package cn.freshchef.recipe.api;

import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.AuditStatus;
import cn.freshchef.common.domain.RecipeSource;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/** 菜谱查询条件（API-RCP-01、02、08）。 */
@Getter
@Setter
public class RecipeQuery extends PageQuery {

    private String keyword;

    private String tag;

    private Boolean featured;

    private RecipeSource source;

    private AuditStatus auditStatus;

    /** 单条详情查询用（API-RCP-02）。 */
    private Long recipeId;

    /** 目标份数（API-RCP-02，1～10）。 */
    @Min(1)
    @Max(10)
    private Integer servings;

    /** 可选当前登录用户编号，用于缺省份数取居家人数。 */
    private Long viewerUserId;

    /** false 为游客/用户端（只看 PUBLISHED），true 为内容管理端（API-RCP-08）。 */
    private boolean adminView;
}
