package cn.freshchef.integration.api;

/**
 * 微信网关：code2session 与订阅消息，3 秒超时。
 */
public interface WechatGateway {

    /** 认证请求 3 秒截止，验证上游字段；密钥从环境配置读取。 */
    WechatIdentity exchangeCode(String code);
}
