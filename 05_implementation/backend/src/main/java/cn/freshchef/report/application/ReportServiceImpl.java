package cn.freshchef.report.application;

import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Category;
import cn.freshchef.report.api.AdviceCommand;
import cn.freshchef.report.api.AdviceView;
import cn.freshchef.report.api.CategoryDetail;
import cn.freshchef.report.api.MonthView;
import cn.freshchef.report.api.ReportService;
import cn.freshchef.report.api.ReportView;
import cn.freshchef.report.domain.MonthlyReport;
import org.springframework.stereotype.Service;

/** ReportService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class ReportServiceImpl implements ReportService {

    @Override
    public ReportView query(Actor actor, YearMonth month) {
        throw new NotImplementedYetException("ReportService.query");
    }

    @Override
    public MonthlyReport archive(Long userId, YearMonth month) {
        throw new NotImplementedYetException("ReportService.archive");
    }

    @Override
    public List<AdviceView> advice(Long userId, YearMonth month) {
        throw new NotImplementedYetException("ReportService.advice");
    }

    @Override
    public void changeAdvice(Actor actor, AdviceCommand cmd) {
        throw new NotImplementedYetException("ReportService.changeAdvice");
    }

    @Override
    public List<MonthView> months(Actor actor) {
        throw new NotImplementedYetException("ReportService.months");
    }

    @Override
    public CategoryDetail category(Actor actor, YearMonth month, Category category) {
        throw new NotImplementedYetException("ReportService.category");
    }

    @Override
    public void archiveAll(YearMonth month) {
        throw new NotImplementedYetException("ReportService.archiveAll");
    }
}
