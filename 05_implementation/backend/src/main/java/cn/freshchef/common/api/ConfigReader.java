package cn.freshchef.common.api;

/**
 * 系统参数读取端口（由 sysadmin 实现）：读取类型化的 ConfigSnapshot。
 */
public interface ConfigReader {

    /** 由 sysadmin 提供实现；强制安全参数在敏感动作前读取权威版本。 */
    ConfigSnapshot readConfig();
}
