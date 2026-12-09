package cn.freshchef.sysadmin.domain;

import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.ConfigValueType;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 system_config（详细设计第 3 章 SystemConfig）。 */
@Getter
@Setter
@TableName(value = "system_config")
public class SystemConfig extends BaseEntity {

    /** 每个键唯一；在 ConfigReader 中转为类型化值（与 id、configKey、configValue 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 每个键唯一；在 ConfigReader 中转为类型化值（与 id、configKey、configValue 共用说明） */
    private String configKey;

    /** 每个键唯一；在 ConfigReader 中转为类型化值（与 id、configKey、configValue 共用说明） */
    private String configValue;

    /** INT/DECIMAL/TEXT，限制参数值的解析方式 */
    private ConfigValueType valueType;

    /** 参数用途和范围 */
    private String description;
}
