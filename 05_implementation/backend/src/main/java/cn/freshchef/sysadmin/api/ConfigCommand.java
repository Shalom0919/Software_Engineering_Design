package cn.freshchef.sysadmin.api;

import java.util.List;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class ConfigCommand {

    /** 整批校验后提交，每项 configKey、configValue。 */
    @NotEmpty
    private List<ConfigItem> items;

    @Getter
    @Setter
    public static class ConfigItem {
        private String configKey;
        private String configValue;
    }
}
