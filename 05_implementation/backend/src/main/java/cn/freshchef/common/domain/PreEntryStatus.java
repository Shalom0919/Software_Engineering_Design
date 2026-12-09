package cn.freshchef.common.domain;

/** 枚举：PreEntryStatus。持久化与 JSON 均使用常量名（概要设计 6.3）。 */
public enum PreEntryStatus {
    REVIEW,
    PENDING,
    CONFIRMED_FOOD,
    CONFIRMED_NON_FOOD,
    DELETED
}
