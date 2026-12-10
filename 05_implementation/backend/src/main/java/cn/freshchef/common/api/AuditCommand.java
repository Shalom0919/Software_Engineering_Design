package cn.freshchef.common.api;

/**
 * 审计追加命令（详细设计 6.10）。前后值传可序列化为 JSON 的对象，调用方不要放密码、令牌与 OpenID。
 *
 * @param operatorId  操作人；匿名登录失败时为 null
 * @param action      动作编码，如 LOGIN_PWD、CONFIG_UPDATE
 * @param target      操作对象标识，如 user:12、config
 * @param beforeValue 变更前内容，可空
 * @param afterValue  变更后内容，可空
 * @param success     结果：true 记 SUCCESS，false 记 FAIL
 */
public record AuditCommand(Long operatorId, String action, String target,
                           Object beforeValue, Object afterValue, boolean success) {
}
