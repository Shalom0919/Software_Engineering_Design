package cn.freshchef.recipe.api;

import cn.freshchef.common.api.PageQuery;
import lombok.Getter;
import lombok.Setter;

/** 保鲜常识查询条件（API-RCP-03、04、12）。 */
@Getter
@Setter
public class TipQuery extends PageQuery {

    /** 单条详情查询用（API-RCP-04）。 */
    private Long tipId;

    private String keyword;

    private Boolean published;

    /** false 为游客/用户端（只看 published=true），true 为内容管理端（API-RCP-12）。 */
    private boolean adminView;
}
