package cn.freshchef.integration.api;

/**
 * AI 额度管理：与小票识别共用额度，预占与失败退还。
 */
public interface QuotaManager {

    /** 读取 ConfigReader 中当日上限，原子预占；对同用户/请求防止重复扣额。 */
    QuotaTicket reserve(Long userId, String requestId);

    /** 成功消费、失败退还；原子状态转移阻止重复退还；键包含预占时自然日。 */
    void settle(QuotaTicket ticket, QuotaOutcome outcome);
}
