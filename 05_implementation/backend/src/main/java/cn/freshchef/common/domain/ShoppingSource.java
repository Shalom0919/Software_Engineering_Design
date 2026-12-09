package cn.freshchef.common.domain;

/** 枚举：ShoppingSource。持久化与 JSON 均使用常量名（概要设计 6.3）。 */
public enum ShoppingSource {
    MANUAL,
    RECIPE,
    MATCH_GAP,
    AI_PLAN
}
