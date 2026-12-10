package cn.freshchef.common.api;

/**
 * 系统参数读取端口（由 sysadmin 实现）：读取类型化的 ConfigSnapshot。
 */
public interface ConfigReader {

    /** 由 sysadmin 提供实现；每次读取 MySQL 中的权威值，不设缓存（概要设计 1.3）。 */
    ConfigSnapshot readConfig();
}
