package cn.freshchef.recipe.api;

import cn.freshchef.common.domain.AuditStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 上下架与精选设置命令（API-RCP-11）。 */
@Getter
@Setter
public class RecipeStatusCommand {

    /** 由路径填入。 */
    private Long recipeId;

    @NotNull
    private Integer version;

    /** 仅允许 PUBLISHED / TAKEN_DOWN，可空。 */
    private AuditStatus auditStatus;

    private Boolean featured;

    /** 下架时必填，不少于 5 字。 */
    private String reason;
}
