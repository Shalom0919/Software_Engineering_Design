package cn.freshchef.integration.api;

/** 额度结算结果：成功不退，失败退还 1 次（详细设计 6.6）。 */
public enum QuotaOutcome {
    SUCCESS,
    FAILED
}
