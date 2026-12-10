package cn.freshchef.common.api;

/**
 * 已通过魔数与大小校验的上传内容。对象键由 common 生成：{@code <用途小写>/<userId>/<随机串>.<扩展名>}。
 *
 * @param objectKey   写入的对象键
 * @param contentType image/jpeg 或 image/png
 * @param content     文件内容（不超过 5 MB）
 */
public record UploadSource(String objectKey, String contentType, byte[] content) {
}
