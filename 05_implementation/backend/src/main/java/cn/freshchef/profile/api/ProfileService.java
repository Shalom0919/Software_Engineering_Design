package cn.freshchef.profile.api;

import java.time.LocalDate;
import java.time.LocalTime;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;

/**
 * profile 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface ProfileService {

    /** 注册或微信首次建号事务内建立唯一偏好记录，默认 2 人、提醒 09:00。 */
    void initialize(Long userId, String nickname);

    /** 返回偏好快照，不返回账号凭据。 */
    ProfileView getOwned(Long userId);

    /** 校验昵称、1～10 人、忌口词；写入后查询采购清单时即时使用新人数。 */
    ProfileView update(Actor actor, ProfileCommand cmd);

    /** 只改居家人数，供首页与清单步进器使用（API-PROF-03）。 */
    Integer changeHousehold(Actor actor, Integer size);

    /**
     * 提供提醒候选用户和提醒时间；已通知筛选由 notify 提供查询，expiry 编排。
     * 返回提醒时间不晚于 time、userId 大于 cursor 的用户，按 userId 升序每页 500 个；cursor 首次传 null。
     */
    Page<ReminderTarget> findDue(LocalDate day, LocalTime time, Long cursor);
}
