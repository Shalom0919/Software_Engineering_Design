package cn.freshchef.common.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.CommonServices;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.FileStore;
import cn.freshchef.common.api.FileView;
import cn.freshchef.common.api.ObjectKey;
import cn.freshchef.common.api.UploadCommand;
import cn.freshchef.common.api.UploadSource;
import cn.freshchef.common.domain.Role;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** 图片上传（API-FILE-01）：按魔数判断真实格式，不信任扩展名；按用途与用户分目录写入对象存储（U16、U30）。 */
@Service
public class CommonServicesImpl implements CommonServices {

    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    private final FileStore fileStore;

    public CommonServicesImpl(FileStore fileStore) {
        this.fileStore = fileStore;
    }

    @Override
    public FileView upload(Actor actor, UploadCommand cmd) {
        if (!"RECEIPT".equals(cmd.purpose()) && !"RECIPE".equals(cmd.purpose())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "purpose 只能是 RECEIPT 或 RECIPE");
        }
        // 小票只属于普通用户；内容管理员只上传官方菜谱配图
        if (actor.role() == Role.CONTENT_ADMIN && !"RECIPE".equals(cmd.purpose())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        byte[] content = cmd.content();
        if (content == null || content.length == 0 || content.length > MAX_BYTES) {
            throw new BizException(ErrorCode.IMAGE_INVALID);
        }
        String ext;
        String contentType;
        if (startsWith(content, JPEG)) {
            ext = "jpg";
            contentType = "image/jpeg";
        } else if (startsWith(content, PNG)) {
            ext = "png";
            contentType = "image/png";
        } else {
            throw new BizException(ErrorCode.IMAGE_INVALID);
        }
        String key = cmd.purpose().toLowerCase(Locale.ROOT) + "/" + actor.userId() + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        ObjectKey stored = fileStore.put(new UploadSource(key, contentType, content));
        return new FileView(stored.objectKey(), stored.url(), content.length);
    }

    private static boolean startsWith(byte[] data, byte[] magic) {
        if (data.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (data[i] != magic[i]) {
                return false;
            }
        }
        return true;
    }
}
