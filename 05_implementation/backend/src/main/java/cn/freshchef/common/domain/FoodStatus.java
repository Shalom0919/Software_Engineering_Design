package cn.freshchef.common.domain;

/** 枚举：FoodStatus。持久化与 JSON 均使用常量名（概要设计 6.3）。 */
public enum FoodStatus {
    NORMAL,
    NEAR,
    URGENT,
    OVERDUE,
    CONSUMED,
    DISCARDED
}
