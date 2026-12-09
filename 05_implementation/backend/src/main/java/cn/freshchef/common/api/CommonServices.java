package cn.freshchef.common.api;

/**
 * common 的对外服务：图片上传（API-FILE-01）。
 */
public interface CommonServices {

    /** 校验魔数、单图 5 MB、用途和归属，调用 FileStore 返回对象键；菜谱保存时另验最多 3 张。 */
    FileView upload(Actor actor, UploadCommand cmd);
}
