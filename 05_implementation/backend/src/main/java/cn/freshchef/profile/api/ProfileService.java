package cn.freshchef.profile.api;

import java.time.LocalDate;
import java.time.LocalTime;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;

/**
 * profile 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface ProfileService {

    /** 注册事务内建立唯一偏好记录，默认提醒 09:00。 */
    void initialize(Long userId);

    /** 返回偏好快照，不返回账号凭据。 */
    ProfileView getOwned(Long userId);

    /** 校验昵称、1～10 人、忌口词；写入后查询采购清单时即时使用新人数。 */
    ProfileView update(Actor actor, ProfileCommand cmd);

    /** 只改居家人数，供首页与清单步进器使用（API-PROF-03）。 */
    Integer changeHousehold(Actor actor, Integer size);

    /** 提供提醒候选用户和提醒时间；已通知筛选由 notify 提供查询，expiry 编排。 */
    Page<ReminderTarget> findDue(LocalDate day, LocalTime time, Long cursor);
}
