package cn.freshchef.expiry.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import cn.freshchef.common.api.Actor;

/**
 * expiry 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface ExpiryService {

    /** 通过 inventory 批量迁移，使用 job_run_log 记录开始、进度与成功。 */
    void migrateDay(LocalDate day);

    /** 分页取得到点用户；先重算该用户状态，再向 notify 发送当天红色食材汇总。 */
    void remindDue(LocalDateTime now);

    /** 启动时检查当天 J1 成功记录并补跑；J2 补当天到点且未完成提醒的用户。 */
    void recover(LocalDateTime now);

    /** 读取库存的已落库状态，按黄/红/灰分组展示。 */
    ExpirySummary summarize(Actor actor);
}
