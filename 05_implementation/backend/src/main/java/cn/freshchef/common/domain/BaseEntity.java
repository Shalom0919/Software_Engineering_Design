package cn.freshchef.common.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 24 张表的持久化对象都带 created_at、updated_at，由数据库默认值与 ON UPDATE 维护。 */
@Getter
@Setter
public abstract class BaseEntity {

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
