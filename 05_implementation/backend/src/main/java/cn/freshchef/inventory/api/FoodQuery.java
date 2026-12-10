package cn.freshchef.inventory.api;

import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.StorageZone;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 库存列表查询条件（API-INV-01）。 */
@Getter
@Setter
public class FoodQuery extends PageQuery {

    private StorageZone storageZone;
    private Category category;
    private List<FoodStatus> statuses;
    private String keyword;
}
