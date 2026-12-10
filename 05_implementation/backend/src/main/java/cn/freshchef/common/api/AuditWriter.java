package cn.freshchef.common.api;

/**
 * 审计端口：脱敏追加，与调用方变更同事务；audit_log 只追加不可改，只读查询供 sysadmin 使用。
 */
public interface AuditWriter {

    /** 追加脱敏审计，与调用方变更同事务；认证失败独立事务提交后再向外抛业务错误。 */
    void appendAudit(AuditCommand cmd);

    /** 只读分页查询审计记录，时间跨度不超过 90 天；供 sysadmin 调用（API-SYS-10）。 */
    Page<AuditView> queryAudit(AuditQuery query);
}
