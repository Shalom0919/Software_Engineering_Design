package cn.freshchef.common.api;

/**
 * 对象存储端口（定义在 common，由 integration 的 COS 适配器实现）。
 */
public interface FileStore {

    /** 实现 common.FileStore；只处理已通过校验的上传流。 */
    ObjectKey put(UploadSource source);
}
