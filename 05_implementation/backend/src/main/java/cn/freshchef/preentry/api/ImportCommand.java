package cn.freshchef.preentry.api;

import cn.freshchef.common.domain.PreEntrySource;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 创建外部预录入批次命令（API-PRE-01）。 */
@Getter
@Setter
public class ImportCommand {

    /** BARCODE / PAY_BILL / GROCERY_ORDER；RECEIPT 与 SHOPPING_LIST 由其他入口创建。 */
    @NotNull
    private PreEntrySource source;

    /** BARCODE 来源必填，13 位 EAN。 */
    @Pattern(regexp = "\\d{13}", message = "条码须为 13 位数字")
    private String barcode;

    /** 账单或订单编号（来自 API-PRE-08），账单来源必填。 */
    @Size(max = 128)
    private String billRef;
}
