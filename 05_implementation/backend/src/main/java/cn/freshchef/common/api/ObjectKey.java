package cn.freshchef.common.api;

/**
 * 写入对象存储的结果。
 *
 * @param objectKey 对象键，业务表只保存它
 * @param url       临时访问地址，供页面预览
 */
public record ObjectKey(String objectKey, String url) {
}
