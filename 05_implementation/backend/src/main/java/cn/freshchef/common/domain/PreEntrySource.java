package cn.freshchef.common.domain;

/** 枚举：PreEntrySource。持久化与 JSON 均使用常量名（概要设计 6.3）。 */
public enum PreEntrySource {
    BARCODE,
    PAY_BILL,
    GROCERY_ORDER,
    RECEIPT,
    SHOPPING_LIST
}
