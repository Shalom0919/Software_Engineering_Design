package cn.freshchef.recipe.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class AuditRecipeCommand {

    private Long recipeId;

    /** 乐观锁版本。 */
    @NotNull
    private Integer version;

    @NotNull
    private Decision decision;

    /** 驳回必须带原因，至少 5 字。 */
    @Size(min = 5)
    private String reason;

    public enum Decision {
        APPROVE, REJECT
    }
}
