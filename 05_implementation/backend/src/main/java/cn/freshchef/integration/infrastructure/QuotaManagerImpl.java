package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.integration.api.QuotaManager;
import cn.freshchef.integration.api.QuotaOutcome;
import cn.freshchef.integration.api.QuotaTicket;
import org.springframework.stereotype.Component;

/** QuotaManager 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Component
public class QuotaManagerImpl implements QuotaManager {

    @Override
    public QuotaTicket reserve(Long userId, String requestId) {
        throw new NotImplementedYetException("QuotaManager.reserve");
    }

    @Override
    public void settle(QuotaTicket ticket, QuotaOutcome outcome) {
        throw new NotImplementedYetException("QuotaManager.settle");
    }
}
