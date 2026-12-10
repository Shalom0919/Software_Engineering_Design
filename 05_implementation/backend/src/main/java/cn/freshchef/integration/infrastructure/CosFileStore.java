package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.FileStore;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.ObjectKey;
import cn.freshchef.common.api.UploadSource;
import org.springframework.stereotype.Component;

/** FileStore 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Component
public class CosFileStore implements FileStore {

    @Override
    public ObjectKey put(UploadSource source) {
        throw new NotImplementedYetException("FileStore.put");
    }

    @Override
    public void delete(String objectKey) {
        throw new NotImplementedYetException("FileStore.delete");
    }
}
