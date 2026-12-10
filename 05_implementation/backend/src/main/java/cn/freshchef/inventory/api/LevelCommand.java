package cn.freshchef.inventory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 更新调料余量命令（API-INV-08；level 取值 FULL / HALF / LOW / EMPTY）。 */
@Getter
@Setter
public class LevelCommand {

    private Long foodId;

    @NotBlank
    @Size(max = 64)
    private String operationId;

    @NotBlank
    private String level;
}
