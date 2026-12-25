package cn.freshchef.ledger.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.ledger.api.DailyExpense;
import cn.freshchef.ledger.api.ExpenseAggregate;
import cn.freshchef.ledger.api.ExpenseCommand;
import cn.freshchef.ledger.api.ExpenseQuery;
import cn.freshchef.ledger.api.ExpenseView;
import cn.freshchef.ledger.api.FoodAmountCommand;
import cn.freshchef.ledger.api.LedgerService;
import cn.freshchef.ledger.domain.ExpenseRecord;
import cn.freshchef.ledger.infrastructure.ExpenseRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 双轨账本服务（详细设计 4.4.1、6.2、6.3）。 */
@Service
public class LedgerServiceImpl implements LedgerService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final ExpenseRecordMapper mapper;

    public LedgerServiceImpl(ExpenseRecordMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public ExpenseView record(ExpenseCommand cmd) {
        if (cmd == null || cmd.userId() == null || cmd.expenseType() == null || cmd.category() == null
                || cmd.amount() == null || cmd.amount().compareTo(BigDecimal.ZERO) < 0
                || cmd.purchaseDate() == null
                || (cmd.foodId() == null && cmd.preEntryItemId() == null)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "记账参数不完整或金额为负");
        }
        ExpenseRecord existing = findExisting(cmd.foodId(), cmd.preEntryItemId());
        if (existing != null) {
            return toView(existing);
        }
        ExpenseRecord row = new ExpenseRecord();
        row.setUserId(cmd.userId());
        row.setFoodId(cmd.foodId());
        row.setPreEntryItemId(cmd.preEntryItemId());
        row.setExpenseType(cmd.expenseType());
        row.setCategory(cmd.category());
        row.setAmount(scale(cmd.amount()));
        row.setPurchaseDate(cmd.purchaseDate());
        try {
            mapper.insert(row);
            return toView(row);
        } catch (DuplicateKeyException e) {
            ExpenseRecord duplicate = findExisting(cmd.foodId(), cmd.preEntryItemId());
            if (duplicate != null) {
                return toView(duplicate);
            }
            throw e;
        }
    }

    @Override
    @Transactional
    public void reviseFoodAmount(FoodAmountCommand cmd) {
        if (cmd == null || cmd.userId() == null || cmd.foodId() == null
                || cmd.amount() == null || cmd.amount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "补录金额参数非法");
        }
        BigDecimal amount = scale(cmd.amount());
        ExpenseRecord existing = mapper.selectOne(new LambdaQueryWrapper<ExpenseRecord>()
                .eq(ExpenseRecord::getUserId, cmd.userId())
                .eq(ExpenseRecord::getFoodId, cmd.foodId()));
        if (existing != null) {
            LambdaUpdateWrapper<ExpenseRecord> update = new LambdaUpdateWrapper<ExpenseRecord>()
                    .eq(ExpenseRecord::getExpenseId, existing.getExpenseId())
                    .set(ExpenseRecord::getAmount, amount);
            if (cmd.category() != null) {
                update.set(ExpenseRecord::getCategory, cmd.category());
            }
            mapper.update(null, update);
            return;
        }
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }
        if (cmd.category() == null || cmd.purchaseDate() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "补建食品账缺少品类或购买日期");
        }
        record(new ExpenseCommand(cmd.userId(), cmd.foodId(), cmd.preEntryItemId(),
                ItemType.FOOD, cmd.category(), amount, cmd.purchaseDate()));
    }

    @Override
    public List<Long> confirmedExpenseIds(Long userId, List<Long> preIds) {
        return mapper.selectList(new LambdaQueryWrapper<ExpenseRecord>()
                .select(ExpenseRecord::getExpenseId)
                .eq(ExpenseRecord::getUserId, userId)
                .in(ExpenseRecord::getPreEntryItemId, preIds)
                .orderByAsc(ExpenseRecord::getPreEntryItemId))
                .stream().map(ExpenseRecord::getExpenseId).toList();
    }

    @Override
    public List<Long> activeUsers(YearMonth month, Long cursor, int size) {
        if (month == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "月份不能为空");
        }
        int limit = Math.min(Math.max(size, 1), 500);
        QueryWrapper<ExpenseRecord> wrapper = new QueryWrapper<ExpenseRecord>()
                .select("DISTINCT user_id")
                .ge("purchase_date", month.atDay(1))
                .le("purchase_date", month.atEndOfMonth())
                .gt(cursor != null, "user_id", cursor)
                .orderByAsc("user_id")
                .last("LIMIT " + limit);
        return mapper.selectObjs(wrapper).stream()
                .map(value -> ((Number) value).longValue())
                .toList();
    }

    @Override
    public ExpenseAggregate aggregate(Long userId, YearMonth month) {
        List<ExpenseRecord> rows = selectByMonth(userId, month);
        BigDecimal foodCost = ZERO;
        BigDecimal nonFoodCost = ZERO;
        Map<Category, BigDecimal> categoryAmounts = new EnumMap<>(Category.class);
        for (ExpenseRecord row : rows) {
            BigDecimal amount = scale(row.getAmount());
            if (row.getExpenseType() == ItemType.FOOD) {
                foodCost = foodCost.add(amount);
            } else {
                nonFoodCost = nonFoodCost.add(amount);
            }
            categoryAmounts.merge(row.getCategory(), amount, BigDecimal::add);
        }
        return new ExpenseAggregate(foodCost, nonFoodCost, foodCost.add(nonFoodCost), categoryAmounts);
    }

    @Override
    public Page<ExpenseView> list(Actor actor, ExpenseQuery query) {
        if (query == null || query.getMonth() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "月份不能为空");
        }
        LocalDate start = query.getMonth().atDay(1);
        LocalDate end = query.getMonth().atEndOfMonth();
        LambdaQueryWrapper<ExpenseRecord> wrapper = new LambdaQueryWrapper<ExpenseRecord>()
                .eq(ExpenseRecord::getUserId, actor.userId())
                .ge(ExpenseRecord::getPurchaseDate, start)
                .le(ExpenseRecord::getPurchaseDate, end)
                .eq(query.getExpenseType() != null, ExpenseRecord::getExpenseType, query.getExpenseType())
                .eq(query.getCategory() != null, ExpenseRecord::getCategory, query.getCategory())
                .orderByDesc(ExpenseRecord::getPurchaseDate, ExpenseRecord::getExpenseId);
        var page = mapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(query.getPage(), query.getSize()),
                wrapper);
        List<ExpenseView> list = page.getRecords().stream().map(this::toView).toList();
        return Page.of(list, page.getTotal());
    }

    @Override
    public List<DailyExpense> daily(Actor actor, YearMonth month) {
        if (month == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "月份不能为空");
        }
        List<ExpenseRecord> rows = selectByMonth(actor.userId(), month);
        Map<LocalDate, BigDecimal[]> byDate = new TreeMap<>();
        for (ExpenseRecord row : rows) {
            BigDecimal[] pair = byDate.computeIfAbsent(row.getPurchaseDate(), d -> new BigDecimal[]{ZERO, ZERO});
            BigDecimal amount = scale(row.getAmount());
            if (row.getExpenseType() == ItemType.FOOD) {
                pair[0] = pair[0].add(amount);
            } else {
                pair[1] = pair[1].add(amount);
            }
        }
        return byDate.entrySet().stream()
                .map(e -> {
                    BigDecimal food = e.getValue()[0];
                    BigDecimal nonFood = e.getValue()[1];
                    return new DailyExpense(e.getKey(), food, nonFood, food.add(nonFood));
                })
                .toList();
    }

    private ExpenseRecord findExisting(Long foodId, Long preEntryItemId) {
        if (foodId != null) {
            ExpenseRecord byFood = mapper.selectOne(new LambdaQueryWrapper<ExpenseRecord>()
                    .eq(ExpenseRecord::getFoodId, foodId));
            if (byFood != null) {
                return byFood;
            }
        }
        if (preEntryItemId != null) {
            return mapper.selectOne(new LambdaQueryWrapper<ExpenseRecord>()
                    .eq(ExpenseRecord::getPreEntryItemId, preEntryItemId));
        }
        return null;
    }

    private List<ExpenseRecord> selectByMonth(Long userId, YearMonth month) {
        if (userId == null || month == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "用户与月份不能为空");
        }
        return mapper.selectList(new LambdaQueryWrapper<ExpenseRecord>()
                .eq(ExpenseRecord::getUserId, userId)
                .ge(ExpenseRecord::getPurchaseDate, month.atDay(1))
                .le(ExpenseRecord::getPurchaseDate, month.atEndOfMonth())
                .orderByAsc(ExpenseRecord::getPurchaseDate, ExpenseRecord::getExpenseId));
    }

    private ExpenseView toView(ExpenseRecord row) {
        String origin = row.getPreEntryItemId() != null ? ExpenseView.ORIGIN_PRE_ENTRY : ExpenseView.ORIGIN_MANUAL;
        return new ExpenseView(row.getExpenseId(), row.getExpenseType(), row.getCategory(),
                scale(row.getAmount()), row.getPurchaseDate(), origin);
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }
}
