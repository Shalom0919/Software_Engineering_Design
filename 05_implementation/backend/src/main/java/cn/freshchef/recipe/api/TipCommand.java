package cn.freshchef.recipe.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 新增或修改保鲜常识命令（API-RCP-13、14）。 */
@Getter
@Setter
public class TipCommand {

    /** 修改时由路径填入；新增成功后由服务回填生成的编号。 */
    private Long tipId;

    @NotBlank
    @Size(min = 2, max = 30)
    private String title;

    @NotBlank
    @Size(max = 2000)
    private String content;

    private Long dictId;

    /** 缺省 true。 */
    private Boolean published;
}
