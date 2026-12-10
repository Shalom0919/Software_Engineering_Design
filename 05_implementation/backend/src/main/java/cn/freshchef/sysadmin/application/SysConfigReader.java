package cn.freshchef.sysadmin.application;

import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.sysadmin.domain.SystemConfig;
import cn.freshchef.sysadmin.infrastructure.SystemConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

/** 每次读取 MySQL 中的权威值，不设缓存（概要设计 1.3）。 */
@Service
public class SysConfigReader implements ConfigReader {

    private final SystemConfigMapper mapper;

    public SysConfigReader(SystemConfigMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public ConfigSnapshot readConfig() {
        return new ConfigSnapshot(mapper.selectList(new LambdaQueryWrapper<SystemConfig>().orderByAsc(SystemConfig::getId))
                .stream()
                .map(c -> new ConfigSnapshot.Item(c.getConfigKey(), c.getConfigValue(), c.getValueType(),
                        c.getDescription(), c.getUpdatedAt()))
                .toList());
    }
}
