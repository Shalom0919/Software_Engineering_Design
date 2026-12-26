package cn.freshchef.report.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.JobCommand;
import cn.freshchef.common.api.JobLease;
import cn.freshchef.common.api.JobRunService;
import cn.freshchef.common.domain.AdviceStatus;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.JobStatus;
import cn.freshchef.inventory.api.FlowAggregate;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.ledger.api.ExpenseAggregate;
import cn.freshchef.ledger.api.LedgerService;
import cn.freshchef.report.api.AdviceCommand;
import cn.freshchef.report.api.AdviceView;
import cn.freshchef.report.api.CategoryDetail;
import cn.freshchef.report.api.CategoryMetric;
import cn.freshchef.report.api.MonthView;
import cn.freshchef.report.api.ReportService;
import cn.freshchef.report.api.ReportView;
import cn.freshchef.report.domain.MonthlyReport;
import cn.freshchef.report.domain.ReduceAdvice;
import cn.freshchef.report.infrastructure.MonthlyReportMapper;
import cn.freshchef.report.infrastructure.ReduceAdviceMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** 月报与减量建议服务（详细设计 4.4.2、6.8）：本月经 ledger/inventory 实时计算，往月优先读归档。 */
@Service
public class ReportServiceImpl implements ReportService {

    private static final String JOB_J3 = "J3";
    private static final int PAGE_SIZE = 500;
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal ONE = new BigDecimal("1");
    private static final BigDecimal THREE = new BigDecimal("3");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal THRESHOLD = new BigDecimal("0.20");
    private static final BigDecimal ADVICE_FACTOR = new BigDecimal("0.80");
    private static final BigDecimal SCORE_UTIL = new BigDecimal("0.7");
    private static final BigDecimal SCORE_TIMELY = new BigDecimal("0.3");

    private final MonthlyReportMapper reportMapper;
    private final ReduceAdviceMapper adviceMapper;
    private final LedgerService ledgerService;
    private final InventoryService inventoryService;
    private final JobRunService jobRunService;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public ReportServiceImpl(MonthlyReportMapper reportMapper, ReduceAdviceMapper adviceMapper,
                             LedgerService ledgerService, InventoryService inventoryService,
                             JobRunService jobRunService, Clock clock,
                             PlatformTransactionManager transactionManager) {
        this.reportMapper = reportMapper;
        this.adviceMapper = adviceMapper;
        this.ledgerService = ledgerService;
        this.inventoryService = inventoryService;
        this.jobRunService = jobRunService;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public ReportView query(Actor actor, YearMonth month) {
        requireMonth(month);
        MonthlyReport archived = findReport(actor.userId(), month);
        ReportView view = archived == null ? computeLive(actor.userId(), month) : fromArchived(archived);
        view.setAdvices(advice(actor.userId(), month));
        return view;
    }

    @Override
    @Transactional
    public MonthlyReport archive(Long userId, YearMonth month) {
        requireMonth(month);
        return doArchive(userId, month);
    }

    @Override
    public List<AdviceView> advice(Long userId, YearMonth month) {
        requireMonth(month);
        List<ReduceAdvice> rows = adviceMapper.selectList(new LambdaQueryWrapper<ReduceAdvice>()
                .eq(ReduceAdvice::getUserId, userId)
                .eq(ReduceAdvice::getApplicableMonth, month)
                .ne(ReduceAdvice::getStatus, AdviceStatus.IGNORED)
                .orderByAsc(ReduceAdvice::getId));
        return rows.stream().map(this::toAdviceView).toList();
    }

    @Override
    @Transactional
    public void changeAdvice(Actor actor, AdviceCommand cmd) {
        if (cmd == null || cmd.getAdviceId() == null || cmd.getStatus() == null
                || cmd.getStatus() == AdviceStatus.SUGGESTED) {
            throw new BizException(ErrorCode.PARAM_INVALID, "建议只能改为 APPLIED 或 IGNORED");
        }
        ReduceAdvice advice = adviceMapper.selectById(cmd.getAdviceId());
        if (advice == null || !advice.getUserId().equals(actor.userId())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (!advice.getApplicableMonth().equals(YearMonth.now(clock))) {
            throw new BizException(ErrorCode.ADVICE_EXPIRED);
        }
        adviceMapper.update(null, new LambdaUpdateWrapper<ReduceAdvice>()
                .eq(ReduceAdvice::getId, advice.getId())
                .set(ReduceAdvice::getStatus, cmd.getStatus()));
    }

    @Override
    public List<MonthView> months(Actor actor) {
        YearMonth current = YearMonth.now(clock);
        Map<YearMonth, Boolean> months = new HashMap<>();
        months.put(current, false);
        for (MonthlyReport row : reportMapper.selectList(new LambdaQueryWrapper<MonthlyReport>()
                .eq(MonthlyReport::getUserId, actor.userId()))) {
            months.put(row.getReportMonth(), true);
        }
        return months.entrySet().stream()
                .sorted(Map.Entry.<YearMonth, Boolean>comparingByKey().reversed())
                .map(entry -> {
                    MonthView view = new MonthView();
                    view.setMonth(entry.getKey().toString());
                    view.setArchived(entry.getValue());
                    return view;
                })
                .toList();
    }

    @Override
    public CategoryDetail category(Actor actor, YearMonth month, Category category) {
        requireMonth(month);
        if (category == null || category == Category.HOUSEHOLD) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请选择食材品类");
        }
        MonthlyReport archived = findReport(actor.userId(), month);
        CategoryMetric metric = findMetric(archived, category);
        CategoryDetail detail = new CategoryDetail();
        if (archived != null && metric == null) {
            // 归档时没有该品类，补录的账单不能改变历史明细。
            detail.setPurchaseAmount(ZERO);
            detail.setWasteAmount(ZERO);
            detail.setTopWasted(List.of());
            return detail;
        }

        FlowAggregate flows = inventoryService.aggregateFlows(actor.userId(), month);
        FlowAggregate.CategoryFlow flow = flows.categories().get(category);
        if (metric != null) {
            detail.setPurchaseAmount(scale2(metric.getPurchaseAmount()));
            detail.setWasteAmount(scale2(metric.getWasteAmount()));
            detail.setPortionWasteRate(metric.getPortionWasteRate());
        } else {
            ExpenseAggregate expenses = ledgerService.aggregate(actor.userId(), month);
            BigDecimal purchase = expenses.categoryAmounts().getOrDefault(category, ZERO);
            BigDecimal waste = flow == null || flow.wasteAmount() == null ? ZERO : flow.wasteAmount();
            BigDecimal consumed = flow == null || flow.consumedPortions() == null ? ZERO : flow.consumedPortions();
            BigDecimal wasted = flow == null || flow.wastedPortions() == null ? ZERO : flow.wastedPortions();
            BigDecimal portions = consumed.add(wasted);
            detail.setPurchaseAmount(scale2(purchase));
            detail.setWasteAmount(scale2(waste));
            detail.setPortionWasteRate(portions.signum() == 0 ? null
                    : scale4(wasted.divide(portions, 6, RoundingMode.HALF_UP)));
        }
        detail.setTopWasted(flow == null || flow.topWasted() == null ? List.of()
                : flow.topWasted().stream().map(item -> {
                    CategoryDetail.TopWastedItem view = new CategoryDetail.TopWastedItem();
                    view.setName(item.name());
                    view.setCount(item.count());
                    view.setWasteAmount(scale2(item.wasteAmount()));
                    return view;
                }).toList());
        return detail;
    }

    @Override
    public void archiveAll(YearMonth month) {
        requireMonth(month);
        JobLease lease = jobRunService.beginJob(new JobCommand(JOB_J3, month.atDay(1)));
        if (lease == null) {
            return;
        }
        int archived = 0;
        try {
            Long cursor = null;
            while (true) {
                TreeSet<Long> candidates = new TreeSet<>(ledgerService.activeUsers(month, cursor, PAGE_SIZE));
                candidates.addAll(inventoryService.activeUsers(month, cursor, PAGE_SIZE));
                // 两侧共用游标，只推进到合并后第一页的末位，避免跳过另一侧的用户。
                List<Long> users = candidates.stream().limit(PAGE_SIZE).toList();
                if (users.isEmpty()) {
                    break;
                }
                for (Long userId : users) {
                    transactionTemplate.executeWithoutResult(status -> doArchive(userId, month));
                    archived++;
                }
                if (users.size() < PAGE_SIZE) {
                    break;
                }
                cursor = users.get(users.size() - 1);
            }
            jobRunService.finishJob(lease, JobStatus.SUCCESS, "users=" + archived);
        } catch (RuntimeException e) {
            jobRunService.finishJob(lease, JobStatus.FAILED, e.getMessage());
            throw e;
        }
    }

    private MonthlyReport doArchive(Long userId, YearMonth month) {
        MonthlyReport existing = findReport(userId, month);
        if (existing != null) {
            return existing;
        }
        ReportView live = computeLive(userId, month);
        LocalDateTime now = LocalDateTime.now(clock);
        MonthlyReport row = new MonthlyReport();
        row.setUserId(userId);
        row.setReportMonth(month);
        row.setTotalCost(live.getTotalCost());
        row.setFoodCost(live.getFoodCost());
        row.setNonFoodCost(live.getNonFoodCost());
        row.setWasteCost(live.getWasteCost());
        row.setCostWasteRate(live.getCostWasteRate());
        row.setUtilRate(live.getUtilRate());
        row.setTimelyRate(live.getTimelyRate());
        row.setScore(live.getScore());
        row.setCategoryMetrics(live.getCategories());
        row.setArchivedAt(now);
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        try {
            reportMapper.insert(row);
        } catch (DuplicateKeyException e) {
            return findReport(userId, month);
        }
        generateAdvices(userId, month.plusMonths(1), live.getCategories());
        return row;
    }

    private ReportView computeLive(Long userId, YearMonth month) {
        ExpenseAggregate expenses = ledgerService.aggregate(userId, month);
        FlowAggregate flows = inventoryService.aggregateFlows(userId, month);

        ReportView view = new ReportView();
        view.setMonth(month.toString());
        view.setArchived(false);
        view.setArchivedAt(null);
        view.setFoodCost(scale2(expenses.foodCost()));
        view.setNonFoodCost(scale2(expenses.nonFoodCost()));
        view.setTotalCost(scale2(expenses.totalCost()));
        view.setWasteCost(scale2(flows.wasteCost()));

        BigDecimal foodCost = expenses.foodCost() == null ? ZERO : expenses.foodCost();
        BigDecimal wasteCost = flows.wasteCost() == null ? ZERO : flows.wasteCost();
        view.setCostWasteRate(foodCost.signum() == 0 ? null
                : scale4(wasteCost.divide(foodCost, 6, RoundingMode.HALF_UP)));

        BigDecimal consumed = flows.consumedPortions() == null ? ZERO : flows.consumedPortions();
        BigDecimal wasted = flows.wastedPortions() == null ? ZERO : flows.wastedPortions();
        BigDecimal portions = consumed.add(wasted);
        view.setUtilRate(portions.signum() == 0 ? null
                : scale4(consumed.divide(portions, 6, RoundingMode.HALF_UP)));

        BigDecimal urgent = flows.urgentQueuePortions() == null ? ZERO : flows.urgentQueuePortions();
        BigDecimal saved = flows.savedUrgentPortions() == null ? ZERO : flows.savedUrgentPortions();
        BigDecimal timely = urgent.signum() == 0 ? scale4(ONE)
                : scale4(saved.divide(urgent, 6, RoundingMode.HALF_UP));
        view.setTimelyRate(timely);

        if (view.getUtilRate() == null) {
            view.setScore(null);
        } else {
            BigDecimal score = HUNDRED.multiply(view.getUtilRate().multiply(SCORE_UTIL)
                    .add(timely.multiply(SCORE_TIMELY)));
            view.setScore(scale1(score));
        }

        view.setCategories(buildMetrics(expenses, flows));
        view.setNotes(notes(view, false));
        view.setAdvices(new ArrayList<>());
        return view;
    }

    private ReportView fromArchived(MonthlyReport row) {
        ReportView view = new ReportView();
        view.setMonth(row.getReportMonth().toString());
        view.setArchived(true);
        view.setArchivedAt(row.getArchivedAt());
        view.setTotalCost(row.getTotalCost());
        view.setFoodCost(row.getFoodCost());
        view.setNonFoodCost(row.getNonFoodCost());
        view.setWasteCost(row.getWasteCost());
        view.setCostWasteRate(row.getCostWasteRate());
        view.setUtilRate(row.getUtilRate());
        view.setTimelyRate(row.getTimelyRate());
        view.setScore(row.getScore());
        view.setCategories(row.getCategoryMetrics() == null ? List.of() : row.getCategoryMetrics());
        view.setNotes(notes(view, true));
        return view;
    }

    private List<CategoryMetric> buildMetrics(ExpenseAggregate expenses, FlowAggregate flows) {
        Map<Category, BigDecimal> amounts = expenses.categoryAmounts();
        Map<Category, FlowAggregate.CategoryFlow> categories = flows.categories();
        TreeSet<Category> all = new TreeSet<>(amounts.keySet());
        all.addAll(categories.keySet());

        List<CategoryMetric> metrics = new ArrayList<>();
        for (Category category : all) {
            if (category == Category.HOUSEHOLD) {
                continue;
            }
            BigDecimal purchase = amounts.getOrDefault(category, ZERO);
            FlowAggregate.CategoryFlow flow = categories.get(category);
            BigDecimal consumed = flow == null || flow.consumedPortions() == null ? ZERO : flow.consumedPortions();
            BigDecimal wasted = flow == null || flow.wastedPortions() == null ? ZERO : flow.wastedPortions();
            BigDecimal waste = flow == null || flow.wasteAmount() == null ? ZERO : flow.wasteAmount();
            BigDecimal portions = consumed.add(wasted);
            if (purchase.signum() == 0 && waste.signum() == 0 && portions.signum() == 0) {
                continue;
            }
            BigDecimal portionRate = portions.signum() == 0 ? null
                    : scale4(wasted.divide(portions, 6, RoundingMode.HALF_UP));
            BigDecimal moneyRate = purchase.signum() == 0 ? null
                    : waste.divide(purchase, 6, RoundingMode.HALF_UP);
            boolean over = (portionRate != null && portionRate.compareTo(THRESHOLD) > 0
                    && portions.compareTo(THREE) >= 0)
                    || (moneyRate != null && moneyRate.compareTo(THRESHOLD) > 0);

            CategoryMetric metric = new CategoryMetric();
            metric.setCategory(category);
            metric.setPurchaseAmount(scale2(purchase));
            metric.setWasteAmount(scale2(waste));
            metric.setPortionWasteRate(portionRate);
            metric.setOverThreshold(over);
            metrics.add(metric);
        }
        return metrics;
    }

    private List<String> notes(ReportView view, boolean archived) {
        List<String> notes = new ArrayList<>();
        if (archived) {
            notes.add("归档后的补录未计入");
        }
        if (view.getCostWasteRate() != null && view.getCostWasteRate().compareTo(ONE) > 0) {
            notes.add("跨月库存导致金额浪费率大于 100%，按自然月口径展示");
        }
        if (view.getTotalCost() != null && view.getTotalCost().signum() == 0
                && view.getWasteCost() != null && view.getWasteCost().signum() == 0) {
            notes.add("本月暂无消费记录");
        }
        return notes;
    }

    private void generateAdvices(Long userId, YearMonth applicableMonth, List<CategoryMetric> metrics) {
        for (CategoryMetric metric : metrics) {
            if (!Boolean.TRUE.equals(metric.getOverThreshold())) {
                continue;
            }
            Long existing = adviceMapper.selectCount(new LambdaQueryWrapper<ReduceAdvice>()
                    .eq(ReduceAdvice::getUserId, userId)
                    .eq(ReduceAdvice::getApplicableMonth, applicableMonth)
                    .eq(ReduceAdvice::getCategory, metric.getCategory()));
            if (existing != null && existing > 0) {
                continue;
            }
            ReduceAdvice advice = new ReduceAdvice();
            advice.setUserId(userId);
            advice.setApplicableMonth(applicableMonth);
            advice.setCategory(metric.getCategory());
            advice.setFactor(ADVICE_FACTOR);
            advice.setStatus(AdviceStatus.SUGGESTED);
            adviceMapper.insert(advice);
        }
    }

    private MonthlyReport findReport(Long userId, YearMonth month) {
        return reportMapper.selectOne(new LambdaQueryWrapper<MonthlyReport>()
                .eq(MonthlyReport::getUserId, userId)
                .eq(MonthlyReport::getReportMonth, month));
    }

    private CategoryMetric findMetric(MonthlyReport report, Category category) {
        if (report == null || report.getCategoryMetrics() == null) {
            return null;
        }
        return report.getCategoryMetrics().stream()
                .filter(metric -> metric.getCategory() == category)
                .findFirst()
                .orElse(null);
    }

    private AdviceView toAdviceView(ReduceAdvice advice) {
        AdviceView view = new AdviceView();
        view.setAdviceId(advice.getId());
        view.setCategory(advice.getCategory());
        view.setFactor(advice.getFactor());
        view.setStatus(advice.getStatus());
        view.setDefaultChecked(advice.getStatus() == AdviceStatus.APPLIED);
        return view;
    }

    private static void requireMonth(YearMonth month) {
        if (month == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "月份不能为空");
        }
    }

    private static BigDecimal scale1(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale2(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale4(BigDecimal value) {
        return value == null ? null : value.setScale(4, RoundingMode.HALF_UP);
    }
}
