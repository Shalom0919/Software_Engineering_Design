package cn.freshchef.common.domain;

/** 枚举：JobStatus。持久化与 JSON 均使用常量名（概要设计 6.3）。 */
public enum JobStatus {
    RUNNING,
    SUCCESS,
    FAILED
}
