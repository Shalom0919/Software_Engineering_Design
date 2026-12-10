package cn.freshchef.common.api;

/**
 * 上传命令（API-FILE-01）。
 *
 * @param purpose RECEIPT 小票 / RECIPE 菜谱配图
 * @param content 文件内容
 */
public record UploadCommand(String purpose, byte[] content) {
}
