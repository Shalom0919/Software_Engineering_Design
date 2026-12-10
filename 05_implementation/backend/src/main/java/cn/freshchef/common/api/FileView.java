package cn.freshchef.common.api;

/** 上传结果（API-FILE-01）。 */
public record FileView(String objectKey, String url, long size) {
}
