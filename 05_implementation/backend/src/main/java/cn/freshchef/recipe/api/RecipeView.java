package cn.freshchef.recipe.api;

import cn.freshchef.common.domain.AuditStatus;
import cn.freshchef.common.domain.RecipeSource;
import cn.freshchef.common.domain.Unit;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 菜谱展示视图（API-RCP-01、02、08～11）。 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RecipeView {

    private Long recipeId;
    private String title;
    private String coverUrl;
    private List<String> tags;
    private Integer cookTimeMinutes;
    private Integer servings;
    private List<String> imageUrls;
    private List<String> steps;
    private RecipeSource source;
    private AuditStatus auditStatus;
    private Boolean featured;
    private Long authorId;
    private String authorNickname;
    private Integer version;
    private LocalDateTime updatedAt;
    private List<IngredientView> ingredients;
    private Boolean favorited;

    /** 菜谱详情中的单条配料视图（API-RCP-02）。 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record IngredientView(String name, Boolean mainIngredient, BigDecimal quantity, Unit unit, String stockState) {
    }
}
