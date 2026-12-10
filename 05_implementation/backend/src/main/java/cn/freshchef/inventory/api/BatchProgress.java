package cn.freshchef.inventory.api;

/**
 * J1 每日临期批量迁移结果（InventoryService.transitBatch 返回）。
 */
public record BatchProgress(int fridgeUpdated, int freezerUpdated, int ambientUpdated) {

    public int totalUpdated() {
        return fridgeUpdated + freezerUpdated + ambientUpdated;
    }
}
