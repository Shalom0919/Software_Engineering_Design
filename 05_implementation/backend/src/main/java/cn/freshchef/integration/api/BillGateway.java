package cn.freshchef.integration.api;

/**
 * 条码与账单网关（Mock）：3 秒超时，只返回候选数据，不写业务表。
 */
public interface BillGateway {

    /** 条码/支付账单/生鲜订单 Mock，3 秒截止；返回外部候选数据，不写业务表。 */
    BillPayload fetchBill(BillQuery query);
}
