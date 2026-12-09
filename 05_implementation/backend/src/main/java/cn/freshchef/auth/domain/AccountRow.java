package cn.freshchef.auth.domain;

import java.time.LocalDateTime;
import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Role;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 user_account（详细设计第 3 章 AccountRow / User）。 */
@Getter
@Setter
@TableName(value = "user_account")
public class AccountRow extends BaseEntity {

    /** 主键；领域三种用户共享 */
    @TableId(type = IdType.AUTO)
    private Long userId;

    /** 账密或微信凭据可空，username/openId 至少一个存在（与 username、passwordHash、openId 共用说明） */
    private String username;

    /** 账密或微信凭据可空，username/openId 至少一个存在（与 username、passwordHash、openId 共用说明） */
    private String passwordHash;

    /** 账密或微信凭据可空，username/openId 至少一个存在（与 username、passwordHash、openId 共用说明） */
    private String openId;

    /** 基线三角色、三账号状态（与 role、accountStatus 共用说明） */
    private Role role;

    /** 基线三角色、三账号状态（与 role、accountStatus 共用说明） */
    private AccountStatus accountStatus;

    /** 连续密码错误与锁定到期（与 failedCount、lockUntil 共用说明） */
    private Integer failedCount;

    /** 连续密码错误与锁定到期（与 failedCount、lockUntil 共用说明） */
    private LocalDateTime lockUntil;

    /** 会话版本栅栏：封禁、改密时递增以吊销旧令牌，详见第 6 章 */
    private Long sessionVersion;
}
