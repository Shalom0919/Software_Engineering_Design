package cn.freshchef.report.api;

import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.domain.Category;
import cn.freshchef.report.domain.MonthlyReport;

/**
 * report 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface ReportService {

    /** 历史月优先读归档；本月经 ledger/inventory 生成实时视图。 */
    ReportView query(Actor actor, YearMonth month);

    /** 一致性读快照内汇总并固化月报，与下月减量建议一起提交；用户/月唯一避免重复。 */
    MonthlyReport archive(Long userId, YearMonth month);

    /** 提供适用当月的 SUGGESTED/APPLIED 建议给 shopping，排除 IGNORED。 */
    List<AdviceView> advice(Long userId, YearMonth month);

    /** 仅修改本人建议状态；应用建议不直接写采购数量，由采购操作确认后执行。 */
    void changeAdvice(Actor actor, AdviceCommand cmd);

    /** 列出有数据的月份及是否归档（API-RPT-02）。 */
    List<MonthView> months(Actor actor);

    /** 品类购入、浪费与高频过期单品；归档月读快照（API-RPT-03）。 */
    CategoryDetail category(Actor actor, YearMonth month, Category category);

    /** 按 ledger 与 inventory 的公开活动用户分页查询并取并集；使用任务日志记录进度。 */
    void archiveAll(YearMonth month);
}
