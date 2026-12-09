package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.integration.api.LlmGateway;
import cn.freshchef.integration.api.LlmRequest;
import cn.freshchef.integration.api.LlmResult;
import cn.freshchef.integration.api.QuotaTicket;
import org.springframework.stereotype.Component;

/** LlmGateway 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Component
public class LlmGatewayImpl implements LlmGateway {

    @Override
    public LlmResult execute(LlmRequest request, QuotaTicket ticket) {
        throw new NotImplementedYetException("LlmGateway.execute");
    }
}
