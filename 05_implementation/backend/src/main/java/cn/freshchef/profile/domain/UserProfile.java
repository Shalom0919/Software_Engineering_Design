package cn.freshchef.profile.domain;

import java.time.LocalTime;
import java.util.List;
import cn.freshchef.common.domain.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Getter;
import lombok.Setter;

/** 对应表 user_profile（详细设计第 3 章 UserProfile）。 */
@Getter
@Setter
@TableName(value = "user_profile", autoResultMap = true)
public class UserProfile extends BaseEntity {

    /** userId 唯一，仅普通用户（与 id、userId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** userId 唯一，仅普通用户（与 id、userId 共用说明） */
    private Long userId;

    /** 昵称与 1～10 人（与 nickname、householdSize 共用说明） */
    private String nickname;

    /** 昵称与 1～10 人（与 nickname、householdSize 共用说明） */
    private Integer householdSize;

    /** 应用层集合，持久化采用 JSON 类型处理器 */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> allergies;

    /** 提醒时间；默认 09:00 */
    private LocalTime reminderTime;
}
