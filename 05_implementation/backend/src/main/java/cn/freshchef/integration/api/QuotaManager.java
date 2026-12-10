package cn.freshchef.integration.api;

/**
 * AI 额度管理：与小票识别共用每日额度，调用前计数、失败退还（详细设计 6.6）。
 */
public interface QuotaManager {

    /** 读取 ConfigReader 中当日上限，Redis 计数加 1，超限立即减回并拒绝；同一 requestId 已有历史时调用方直接返回，不再计数。 */
    QuotaTicket reserve(Long userId, String requestId);

    /** 成功不做处理；失败将当日计数减 1。 */
    void settle(QuotaTicket ticket, QuotaOutcome outcome);
}
