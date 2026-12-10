package cn.freshchef.common.api;

/**
 * 对象存储端口（定义在 common，由 integration 的 COS 适配器实现）。
 */
public interface FileStore {

    /** 只处理已通过校验的上传流；按 source 给定的对象键写入，返回对象键与临时访问地址。 */
    ObjectKey put(UploadSource source);

    /** 删除对象，不存在视为成功（J4 使用）。 */
    void delete(String objectKey);
}
