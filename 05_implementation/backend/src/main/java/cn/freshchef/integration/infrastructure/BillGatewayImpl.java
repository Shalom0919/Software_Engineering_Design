package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.integration.api.BillGateway;
import cn.freshchef.integration.api.BillPayload;
import cn.freshchef.integration.api.BillQuery;
import org.springframework.stereotype.Component;

/** BillGateway 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Component
public class BillGatewayImpl implements BillGateway {

    @Override
    public BillPayload fetchBill(BillQuery query) {
        throw new NotImplementedYetException("BillGateway.fetchBill");
    }
}
