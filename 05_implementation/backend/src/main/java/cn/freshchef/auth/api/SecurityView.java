package cn.freshchef.auth.api;

/** 账号安全状态（API-AUTH-05）；不含密码哈希与 OpenID。 */
public record SecurityView(String username, boolean passwordSet, boolean wechatBound) {
}
