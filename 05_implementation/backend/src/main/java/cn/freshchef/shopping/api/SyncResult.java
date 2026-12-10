package cn.freshchef.shopping.api;

import cn.freshchef.common.domain.ShoppingStatus;
import java.util.List;

/** 弱网勾选同步结果（API-SHOP-08）。 */
public record SyncResult(List<ItemResult> results) {

    public record ItemResult(Long itemId, boolean accepted, ShoppingStatus buyStatus) {
    }
}
