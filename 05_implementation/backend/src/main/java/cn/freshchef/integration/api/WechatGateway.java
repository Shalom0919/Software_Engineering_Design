package cn.freshchef.integration.api;

import cn.freshchef.common.domain.PushResult;
import java.util.Map;

/**
 * 微信网关：code2session 与订阅消息，3 秒超时。
 */
public interface WechatGateway {

    /** 认证请求 3 秒截止，验证上游字段；密钥从环境配置读取。 */
    WechatIdentity exchangeCode(String code);

    /**
     * 发送一次性订阅消息（临期提醒）。
     *
     * @param openId     接收人 OpenID
     * @param templateId 临期提醒模板编号
     * @param data       模板数据键值，对应食材名称、过期日期与温馨提示
     * @return SUCCESS；用户拒收或无授权返回 NO_QUOTA；其余失败返回 FAILED（由 notify 记 push_log 并转站内）
     */
    PushResult sendSubscribe(String openId, String templateId, Map<String, String> data);
}
