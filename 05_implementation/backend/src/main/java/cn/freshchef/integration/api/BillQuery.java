package cn.freshchef.integration.api;

import cn.freshchef.common.domain.PreEntrySource;
import lombok.Getter;
import lombok.Setter;

/**
 * 条码与账单查询条件（对应概要设计 5.2）。
 * BARCODE 用 barcode；PAY_BILL / GROCERY_ORDER 列表用 payerRef、days，明细用 billRef。
 */
@Getter
@Setter
public class BillQuery {

    private PreEntrySource source;
    private String barcode;
    private String billRef;
    /** 模拟付款人标识，由 preentry 按用户编号生成。 */
    private String payerRef;
    /** 回看天数 1--30。 */
    private Integer days;
}
