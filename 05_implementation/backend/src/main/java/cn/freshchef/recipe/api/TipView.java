package cn.freshchef.recipe.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 保鲜常识展示视图（API-RCP-03、04、12）。 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TipView {

    private Long tipId;
    private String title;
    private Long dictId;
    private String dictName;
    private String summary;
    private String content;
    private Boolean published;
    private LocalDateTime updatedAt;
}
