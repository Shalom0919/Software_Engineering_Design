package cn.freshchef.integration.api;

import lombok.Getter;
import lombok.Setter;

/**
 * code2session 换取的身份。auth 只用 openId（API-AUTH-02、07）；其余字段由 integration 负责人按需补充。
 */
@Getter
@Setter
public class WechatIdentity {

    private String openId;
}
