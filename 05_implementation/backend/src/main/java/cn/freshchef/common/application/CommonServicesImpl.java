package cn.freshchef.common.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.CommonServices;
import cn.freshchef.common.api.FileView;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.UploadCommand;
import org.springframework.stereotype.Service;

/** CommonServices 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class CommonServicesImpl implements CommonServices {

    @Override
    public FileView upload(Actor actor, UploadCommand cmd) {
        throw new NotImplementedYetException("CommonServices.upload");
    }
}
