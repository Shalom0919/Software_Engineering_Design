package cn.freshchef.sysadmin.api;

import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import lombok.Getter;
import lombok.Setter;

/** 字典项查询条件（API-SYS-06）；keyword 按标准名称模糊匹配。 */
@Getter
@Setter
public class DictionaryQuery extends PageQuery {

    private String keyword;

    private ItemType itemType;

    private Category category;
}
