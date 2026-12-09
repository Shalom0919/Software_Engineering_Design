package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.integration.api.WechatGateway;
import cn.freshchef.integration.api.WechatIdentity;
import org.springframework.stereotype.Component;

/** WechatGateway 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Component
public class WechatGatewayImpl implements WechatGateway {

    @Override
    public WechatIdentity exchangeCode(String code) {
        throw new NotImplementedYetException("WechatGateway.exchangeCode");
    }
}
