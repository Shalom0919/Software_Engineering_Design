package cn.freshchef.common.api;

/**
 * 审计追加端口：脱敏追加，与调用方变更同事务；audit_log 只追加不可改。
 */
public interface AuditWriter {

    /** 追加脱敏审计，与调用方变更同事务；认证失败独立事务提交后再向外抛业务错误。 */
    void appendAudit(AuditCommand cmd);
}
