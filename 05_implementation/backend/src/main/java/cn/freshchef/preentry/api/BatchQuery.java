package cn.freshchef.preentry.api;

import cn.freshchef.common.api.PageQuery;
import lombok.Getter;
import lombok.Setter;

/** 预录入批次列表查询条件（API-PRE-07）：缺省只看未确认批次。 */
@Getter
@Setter
public class BatchQuery extends PageQuery {

    private Boolean confirmed = false;
}
