package cn.freshchef.inventory.api;

/** 库存概览统计（API-INV-02）。 */
public record InventoryOverview(
        int totalCount,
        int fridgeCount,
        int freezerCount,
        int ambientCount,
        int nearCount,
        int urgentCount,
        int overdueCount,
        int staleSeasoningCount) {
}
