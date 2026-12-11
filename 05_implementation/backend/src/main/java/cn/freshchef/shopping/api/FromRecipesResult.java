package cn.freshchef.shopping.api;

import java.util.List;

/** 按菜谱加入采购清单返回结果（API-SHOP-03）。 */
public record FromRecipesResult(List<ShoppingView> items, List<String> skipped) {
}
