package cn.freshchef.integration.api;

/**
 * 大模型网关：8 秒端到端超时，结构错误向调用方返回受控失败。
 */
public interface LlmGateway {

    /** 小票和配菜使用同一 QuotaManager；8 秒端到端上游截止，结构错误向调用方返回受控失败。 */
    LlmResult execute(LlmRequest request, QuotaTicket ticket);
}
