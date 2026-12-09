package cn.freshchef.sysadmin.application;

import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.NotImplementedYetException;
import org.springframework.stereotype.Service;

/** ConfigReader 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class SysConfigReader implements ConfigReader {

    @Override
    public ConfigSnapshot readConfig() {
        throw new NotImplementedYetException("ConfigReader.readConfig");
    }
}
