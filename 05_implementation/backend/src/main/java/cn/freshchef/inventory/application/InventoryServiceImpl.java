package cn.freshchef.inventory.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FlowType;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.inventory.api.BatchProgress;
import cn.freshchef.inventory.api.ConfirmedFood;
import cn.freshchef.inventory.api.ConsumeCommand;
import cn.freshchef.inventory.api.DeductionPlan;
import cn.freshchef.inventory.api.DiscardCommand;
import cn.freshchef.inventory.api.EstimateQuery;
import cn.freshchef.inventory.api.FlowAggregate;
import cn.freshchef.inventory.api.FlowView;
import cn.freshchef.inventory.api.FoodCommand;
import cn.freshchef.inventory.api.FoodEstimate;
import cn.freshchef.inventory.api.FoodQuery;
import cn.freshchef.inventory.api.FoodSnapshot;
import cn.freshchef.inventory.api.FoodUpdateCommand;
import cn.freshchef.inventory.api.FoodView;
import cn.freshchef.inventory.api.InventoryOverview;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.inventory.api.LevelCommand;
import cn.freshchef.inventory.domain.ConsumptionLog;
import cn.freshchef.inventory.domain.FoodItem;
import cn.freshchef.inventory.infrastructure.ConsumptionLogMapper;
import cn.freshchef.inventory.infrastructure.FoodItemMapper;
import cn.freshchef.ledger.api.ExpenseCommand;
import cn.freshchef.ledger.api.ExpenseView;
import cn.freshchef.ledger.api.FoodAmountCommand;
import cn.freshchef.ledger.api.LedgerService;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.sysadmin.api.DictionaryView;
import cn.freshchef.sysadmin.api.SystemAdminService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 冰箱库存、核销、撤销与统计服务（详细设计 4.2.1、6.3、6.4、6.7）。 */
@Service
public class InventoryServiceImpl implements InventoryService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal ZERO_RATIO = new BigDecimal("0.0000");
    private static final BigDecimal ONE_RATIO = new BigDecimal("1.0000");
    private static final List<FoodStatus> ACTIVE_STATUSES = List.of(
            FoodStatus.NORMAL, FoodStatus.NEAR, FoodStatus.URGENT, FoodStatus.OVERDUE);
    private static final String ORDER_BY_URGENCY =
            "CASE status WHEN 'OVERDUE' THEN 1 WHEN 'URGENT' THEN 2 WHEN 'NEAR' THEN 3 WHEN 'NORMAL' THEN 4 ELSE 5 END";

    private final FoodItemMapper foodMapper;
    private final ConsumptionLogMapper logMapper;
    private final LedgerService ledgerService;
    private final ProfileService profileService;
    private final SystemAdminService sysadminService;
    private final ConfigReader configReader;
    private final Clock clock;

    public InventoryServiceImpl(FoodItemMapper foodMapper, ConsumptionLogMapper logMapper,
                                LedgerService ledgerService, ProfileService profileService,
                                SystemAdminService sysadminService, ConfigReader configReader,
                                Clock clock) {
        this.foodMapper = foodMapper;
        this.logMapper = logMapper;
        this.ledgerService = ledgerService;
        this.profileService = profileService;
        this.sysadminService = sysadminService;
        this.configReader = configReader;
        this.clock = clock;
    }

    @Override
    @Transactional
    public FoodView addManual(Actor actor, FoodCommand cmd) {
        LocalDate today = LocalDate.now(clock);
        validateFoodInput(cmd.getName(), cmd.getCategory(), cmd.getQuantity(), cmd.getUnit(),
                cmd.getPrice(), cmd.getStorageZone(), cmd.getPurchaseDate(), cmd.getExpireDate(), today);
        String name = cmd.getName().trim();
        Long dictId = sysadminService.match(name)
                .filter(d -> d.itemType() == ItemType.FOOD)
                .map(DictionaryView::dictId)
                .orElse(null);
        return insertFoodAndLedger(actor.userId(), null, dictId, name, cmd.getCategory(),
                cmd.getStorageZone(), cmd.getQuantity(), cmd.getUnit(),
                cmd.getPrice() == null ? ZERO : scale2(cmd.getPrice()),
                cmd.getPurchaseDate(), cmd.getExpireDate(), today);
    }

    @Override
    @Transactional
    public FoodView acceptConfirmed(ConfirmedFood cmd) {
        if (cmd == null || cmd.userId() == null || cmd.preEntryItemId() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "预录入入库参数不完整");
        }
        LocalDate today = LocalDate.now(clock);
        FoodItem existing = foodMapper.selectOne(new LambdaQueryWrapper<FoodItem>()
                .eq(FoodItem::getPreEntryItemId, cmd.preEntryItemId()));
        if (existing != null) {
            Long expenseId = existing.getPrice() != null && existing.getPrice().compareTo(BigDecimal.ZERO) > 0
                    ? ledgerService.record(new ExpenseCommand(existing.getUserId(), existing.getFoodId(),
                            existing.getPreEntryItemId(), ItemType.FOOD, existing.getCategory(),
                            existing.getPrice(), existing.getPurchaseDate())).expenseId()
                    : null;
            return createdView(existing, expenseId, today);
        }
        validateFoodInput(cmd.name(), cmd.category(), cmd.quantity(), cmd.unit(),
                cmd.price(), cmd.storageZone(), cmd.purchaseDate(), cmd.expireDate(), today);
        return insertFoodAndLedger(cmd.userId(), cmd.preEntryItemId(), cmd.dictId(), cmd.name().trim(),
                cmd.category(), cmd.storageZone(), cmd.quantity(), cmd.unit(),
                cmd.price() == null ? ZERO : scale2(cmd.price()),
                cmd.purchaseDate(), cmd.expireDate(), today);
    }

    @Override
    public Page<FoodView> list(Actor actor, FoodQuery query) {
        LocalDate today = LocalDate.now(clock);
        List<FoodStatus> statuses = (query.getStatuses() == null || query.getStatuses().isEmpty())
                ? ACTIVE_STATUSES : query.getStatuses();
        String kw = query.getKeyword() == null || query.getKeyword().isBlank() ? null : query.getKeyword().trim();
        QueryWrapper<FoodItem> wrapper = new QueryWrapper<FoodItem>()
                .eq("user_id", actor.userId())
                .eq(query.getStorageZone() != null, "storage_zone",
                        query.getStorageZone() == null ? null : query.getStorageZone().name())
                .eq(query.getCategory() != null, "category",
                        query.getCategory() == null ? null : query.getCategory().name())
                .in("status", statuses.stream().map(Enum::name).toList())
                .like(kw != null, "name", kw)
                .orderByAsc(ORDER_BY_URGENCY)
                .orderByAsc("expire_date", "food_id");
        var page = foodMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(query.getPage(), query.getSize()),
                wrapper);
        List<FoodView> list = page.getRecords().stream().map(item -> fullView(item, today)).toList();
        return Page.of(list, page.getTotal());
    }

    @Override
    public InventoryOverview overview(Actor actor) {
        LocalDateTime staleBefore = LocalDateTime.now(clock).minusDays(14);
        List<FoodItem> active = foodMapper.selectList(new LambdaQueryWrapper<FoodItem>()
                .eq(FoodItem::getUserId, actor.userId())
                .in(FoodItem::getStatus, ACTIVE_STATUSES));
        int fridge = 0, freezer = 0, ambient = 0, near = 0, urgent = 0, overdue = 0, staleSeasoning = 0;
        for (FoodItem item : active) {
            switch (item.getStorageZone()) {
                case FRIDGE -> fridge++;
                case FREEZER -> freezer++;
                case AMBIENT -> ambient++;
            }
            switch (item.getStatus()) {
                case NEAR -> near++;
                case URGENT -> urgent++;
                case OVERDUE -> overdue++;
                default -> { }
            }
            if (item.getCategory() == Category.SEASONING
                    && item.getUpdatedAt() != null
                    && item.getUpdatedAt().isBefore(staleBefore)) {
                staleSeasoning++;
            }
        }
        return new InventoryOverview(active.size(), fridge, freezer, ambient, near, urgent, overdue, staleSeasoning);
    }

    @Override
    public FoodEstimate estimate(Actor actor, EstimateQuery query) {
        if (query == null || query.getName() == null || query.getName().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "食材名称不能为空");
        }
        if ((query.getQuantity() == null) != (query.getUnit() == null)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "数量与单位须同时填写或同时留空");
        }
        LocalDate today = LocalDate.now(clock);
        LocalDate purchaseDate = query.getPurchaseDate() != null ? query.getPurchaseDate() : today;
        if (purchaseDate.isAfter(today)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "购买日期不能晚于今天");
        }
        if (query.getExpireDate() != null && !query.getExpireDate().isAfter(purchaseDate)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "过期日期必须晚于购买日期");
        }
        Optional<DictionaryView> dictOpt = sysadminService.match(query.getName().trim())
                .filter(d -> d.itemType() == ItemType.FOOD);
        if (dictOpt.isEmpty()) {
            return new FoodEstimate(null, null, query.getStorageZone(), null, null, false,
                    "未命中标准食材字典，请手动填写分类与过期日期");
        }
        DictionaryView dict = dictOpt.get();
        StorageZone zone = query.getStorageZone() != null ? query.getStorageZone() : dict.defaultZone();
        Integer shelfDays = defaultShelfDays(dict, zone);
        LocalDate suggestedExpire = shelfDays != null ? purchaseDate.plusDays(shelfDays) : null;

        Integer estimatedDays = null;
        if (query.getQuantity() != null && query.getUnit() != null && dict.baseUnit() != null) {
            BigDecimal rate = resolveDailyRate(actor.userId(), dict);
            if (rate != null && rate.compareTo(BigDecimal.ZERO) > 0
                    && isConvertible(query.getUnit(), dict.baseUnit())) {
                BigDecimal qtyInBase = convert(query.getQuantity(), query.getUnit(), dict.baseUnit());
                int household = profileService.getOwned(actor.userId()).householdSize();
                BigDecimal dailyTotal = rate.multiply(BigDecimal.valueOf(household));
                int days = qtyInBase.divide(dailyTotal, 0, RoundingMode.CEILING).intValue();
                estimatedDays = Math.max(1, days);
            }
        }
        LocalDate expiry = query.getExpireDate() != null ? query.getExpireDate() : suggestedExpire;
        Long remainingDays = expiry == null ? null : ChronoUnit.DAYS.between(today, expiry);
        boolean overstock = remainingDays != null && estimatedDays != null && estimatedDays > remainingDays;
        String hint = buildEstimateHint(remainingDays, estimatedDays, overstock);
        return new FoodEstimate(dict.dictId(), dict.category(), zone, suggestedExpire, estimatedDays, overstock, hint);
    }

    @Override
    @Transactional
    public FoodView update(Actor actor, FoodUpdateCommand cmd) {
        FoodItem item = requireOwned(actor.userId(), cmd.getFoodId());
        if (isTerminal(item.getStatus())) {
            throw new BizException(ErrorCode.FOOD_NOT_EDITABLE);
        }
        String name = cmd.getName() != null ? cmd.getName().trim() : item.getName();
        if (name.isEmpty() || name.length() > 20) {
            throw new BizException(ErrorCode.PARAM_INVALID, "名称须为 1～20 字");
        }
        Category category = cmd.getCategory() != null ? cmd.getCategory() : item.getCategory();
        if (category == Category.HOUSEHOLD) {
            throw new BizException(ErrorCode.PARAM_INVALID, "食材品类不能为日用品");
        }
        StorageZone zone = cmd.getStorageZone() != null ? cmd.getStorageZone() : item.getStorageZone();
        LocalDate expireDate = cmd.getExpireDate() != null ? cmd.getExpireDate() : item.getExpireDate();
        if (!expireDate.isAfter(item.getPurchaseDate())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "过期日期必须晚于购买日期");
        }
        BigDecimal price = cmd.getPrice() != null ? scale2(cmd.getPrice()) : item.getPrice();
        if (price.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "金额不能为负");
        }

        LocalDate today = LocalDate.now(clock);
        StatusResult computed = computeStatus(zone, expireDate, today, configReader.readConfig());
        foodMapper.update(null, new LambdaUpdateWrapper<FoodItem>()
                .eq(FoodItem::getFoodId, item.getFoodId())
                .set(FoodItem::getName, name)
                .set(FoodItem::getCategory, category)
                .set(FoodItem::getStorageZone, zone)
                .set(FoodItem::getExpireDate, expireDate)
                .set(FoodItem::getPrice, price)
                .set(FoodItem::getStatus, computed.status())
                .set(FoodItem::getOverdueDays, computed.overdueDays())
                .set(FoodItem::getUpdatedAt, LocalDateTime.now(clock)));

        if (cmd.getPrice() != null || cmd.getCategory() != null) {
            ledgerService.reviseFoodAmount(new FoodAmountCommand(
                    actor.userId(), item.getFoodId(), item.getPreEntryItemId(),
                    category, price, item.getPurchaseDate()));
        }
        FoodItem updated = foodMapper.selectById(item.getFoodId());
        return fullView(updated, today);
    }

    @Override
    @Transactional
    public FlowView consume(Actor actor, ConsumeCommand cmd) {
        FoodItem item = requireOwned(actor.userId(), cmd.getFoodId());
        ConsumptionLog dup = findIdempotentLog(actor.userId(), FlowType.CONSUME, cmd.getOperationId(), item.getFoodId());
        if (dup != null) {
            return toFlowView(dup, item, false);
        }
        if (isTerminal(item.getStatus())) {
            throw new BizException(ErrorCode.QUANTITY_EXCEEDS_REMAINING);
        }
        boolean useAll = Boolean.TRUE.equals(cmd.getUseAll());
        BigDecimal deduct;
        if (useAll) {
            deduct = item.getQuantity();
        } else {
            if (cmd.getQuantity() == null || cmd.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.PARAM_INVALID, "扣减数量必须大于 0");
            }
            Unit inputUnit = cmd.getUnit() != null ? cmd.getUnit() : item.getUnit();
            deduct = convertOrThrow(cmd.getQuantity(), inputUnit, item.getUnit());
        }
        return executeDeduction(actor.userId(), item, FlowType.CONSUME, cmd.getOperationId(),
                deduct, ErrorCode.QUANTITY_EXCEEDS_REMAINING);
    }

    @Override
    @Transactional
    public FlowView discard(Actor actor, DiscardCommand cmd) {
        FoodItem item = requireOwned(actor.userId(), cmd.getFoodId());
        ConsumptionLog dup = findIdempotentLog(actor.userId(), FlowType.WASTE, cmd.getOperationId(), item.getFoodId());
        if (dup != null) {
            return toFlowView(dup, item, true);
        }
        if (isTerminal(item.getStatus())) {
            throw new BizException(ErrorCode.QUANTITY_EXCEEDS_REMAINING);
        }
        BigDecimal deduct;
        if (cmd.getQuantity() == null) {
            deduct = item.getQuantity();
        } else {
            if (cmd.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.PARAM_INVALID, "丢弃数量必须大于 0");
            }
            Unit inputUnit = cmd.getUnit() != null ? cmd.getUnit() : item.getUnit();
            deduct = convertOrThrow(cmd.getQuantity(), inputUnit, item.getUnit());
        }
        return executeDeduction(actor.userId(), item, FlowType.WASTE, cmd.getOperationId(),
                deduct, ErrorCode.QUANTITY_EXCEEDS_REMAINING);
    }

    @Override
    @Transactional
    public FlowView updateLevel(Actor actor, LevelCommand cmd) {
        FoodItem item = requireOwned(actor.userId(), cmd.getFoodId());
        if (item.getCategory() != Category.SEASONING) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅调料品类支持余量档位更新");
        }
        BigDecimal ratio = switch (cmd.getLevel()) {
            case "FULL" -> new BigDecimal("1.00");
            case "HALF" -> new BigDecimal("0.50");
            case "LOW" -> new BigDecimal("0.20");
            case "EMPTY" -> ZERO;
            default -> throw new BizException(ErrorCode.PARAM_INVALID, "非法余量档位");
        };
        ConsumptionLog dup = findIdempotentLog(actor.userId(), FlowType.CONSUME, cmd.getOperationId(), item.getFoodId());
        if (dup != null) {
            return toFlowView(dup, item, false);
        }
        if (isTerminal(item.getStatus())) {
            throw new BizException(ErrorCode.QUANTITY_EXCEEDS_REMAINING);
        }
        BigDecimal target = scale2(item.getInitialQuantity().multiply(ratio));
        BigDecimal diff = item.getQuantity().subtract(target);
        if (diff.compareTo(BigDecimal.ZERO) > 0) {
            return executeDeduction(actor.userId(), item, FlowType.CONSUME, cmd.getOperationId(),
                    diff, ErrorCode.QUANTITY_EXCEEDS_REMAINING);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        foodMapper.update(null, new LambdaUpdateWrapper<FoodItem>()
                .eq(FoodItem::getFoodId, item.getFoodId())
                .set(FoodItem::getQuantity, target)
                .set(FoodItem::getUpdatedAt, now));
        FlowView view = new FlowView();
        view.setFoodId(item.getFoodId());
        view.setRemainingQuantity(target);
        view.setStatus(item.getStatus());
        return view;
    }

    @Override
    @Transactional
    public FoodView revoke(Actor actor, Long logId) {
        ConsumptionLog log = logMapper.selectById(logId);
        if (log == null || !log.getUserId().equals(actor.userId())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        LocalDate today = LocalDate.now(clock);
        if (!log.getOccurredAt().toLocalDate().equals(today)) {
            throw new BizException(ErrorCode.LOG_NOT_REVOCABLE);
        }
        Long newerCount = logMapper.selectCount(new LambdaQueryWrapper<ConsumptionLog>()
                .eq(ConsumptionLog::getFoodId, log.getFoodId())
                .gt(ConsumptionLog::getLogId, log.getLogId()));
        if (newerCount > 0) {
            throw new BizException(ErrorCode.LOG_NOT_REVOCABLE);
        }
        FoodItem item = requireOwned(actor.userId(), log.getFoodId());
        BigDecimal restoredQty = scale2(item.getQuantity().add(log.getQuantity()));
        StatusResult computed = computeStatus(item.getStorageZone(), item.getExpireDate(), today, configReader.readConfig());

        logMapper.deleteById(log.getLogId());
        foodMapper.update(null, new LambdaUpdateWrapper<FoodItem>()
                .eq(FoodItem::getFoodId, item.getFoodId())
                .set(FoodItem::getQuantity, restoredQty)
                .set(FoodItem::getStatus, computed.status())
                .set(FoodItem::getOverdueDays, computed.overdueDays())
                .set(FoodItem::getUpdatedAt, LocalDateTime.now(clock)));

        FoodView view = new FoodView();
        view.setFoodId(item.getFoodId());
        view.setRemainingQuantity(restoredQty);
        view.setStatus(computed.status());
        return view;
    }

    @Override
    @Transactional
    public List<FlowView> consumePlan(Actor actor, DeductionPlan plan) {
        if (plan == null || plan.getOperationId() == null || plan.getOperationId().isBlank()
                || plan.getLines() == null || plan.getLines().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "扣减计划不能为空");
        }
        List<FlowView> results = new ArrayList<>();
        for (DeductionPlan.Line line : plan.getLines()) {
            if (line.getFoodId() == null || line.getQuantity() == null
                    || line.getQuantity().compareTo(BigDecimal.ZERO) <= 0 || line.getUnit() == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "扣减行参数不合法");
            }
            FoodItem item = foodMapper.selectById(line.getFoodId());
            if (item == null || !item.getUserId().equals(actor.userId())) {
                throw new BizException(ErrorCode.STOCK_CHANGED);
            }
            ConsumptionLog dup = findIdempotentLog(actor.userId(), FlowType.CONSUME,
                    plan.getOperationId(), item.getFoodId());
            if (dup != null) {
                results.add(toFlowView(dup, item, false));
                continue;
            }
            if (isTerminal(item.getStatus())) {
                throw new BizException(ErrorCode.STOCK_CHANGED);
            }
            BigDecimal deduct = convertOrThrow(line.getQuantity(), line.getUnit(), item.getUnit());
            results.add(executeDeduction(actor.userId(), item, FlowType.CONSUME,
                    plan.getOperationId(), deduct, ErrorCode.STOCK_CHANGED));
        }
        return results;
    }

    @Override
    @Transactional
    public BatchProgress transitBatch(LocalDate today) {
        ConfigSnapshot cfg = configReader.readConfig();
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate fridgeUrgent = today.plusDays(cfg.intValue(ConfigSnapshot.FRIDGE_URGENT_DAYS));
        LocalDate fridgeNear = today.plusDays(cfg.intValue(ConfigSnapshot.FRIDGE_NEAR_DAYS));
        LocalDate freezerUrgent = today.plusDays(cfg.intValue(ConfigSnapshot.FREEZER_URGENT_DAYS));
        LocalDate freezerNear = today.plusDays(cfg.intValue(ConfigSnapshot.FREEZER_NEAR_DAYS));

        int fridge = foodMapper.transitZone(StorageZone.FRIDGE.name(), today, fridgeUrgent, fridgeNear, now);
        int freezer = foodMapper.transitZone(StorageZone.FREEZER.name(), today, freezerUrgent, freezerNear, now);
        int ambient = foodMapper.transitZone(StorageZone.AMBIENT.name(), today, fridgeUrgent, fridgeNear, now);
        return new BatchProgress(fridge, freezer, ambient);
    }

    @Override
    public List<FoodSnapshot> listAvailable(Long userId) {
        LocalDate today = LocalDate.now(clock);
        List<FoodItem> active = foodMapper.selectList(new LambdaQueryWrapper<FoodItem>()
                .eq(FoodItem::getUserId, userId)
                .in(FoodItem::getStatus, ACTIVE_STATUSES)
                .orderByAsc(FoodItem::getExpireDate, FoodItem::getFoodId));
        return active.stream()
                .map(item -> new FoodSnapshot(
                        item.getFoodId(),
                        item.getDictId(),
                        item.getName(),
                        item.getCategory(),
                        item.getStorageZone(),
                        scale2(item.getQuantity()),
                        item.getUnit(),
                        item.getExpireDate(),
                        item.getStatus(),
                        (int) ChronoUnit.DAYS.between(today, item.getExpireDate()),
                        item.getOverdueDays()))
                .toList();
    }

    @Override
    public List<String> listUrgentNames(Long userId, LocalDate today) {
        ConfigSnapshot config = configReader.readConfig();
        return listAvailable(userId).stream()
                .filter(item -> computeStatus(item.storageZone(), item.expireDate(), today, config).status()
                        == FoodStatus.URGENT)
                .map(FoodSnapshot::name)
                .toList();
    }

    @Override
    public List<Long> confirmedFoodIds(Long userId, List<Long> preIds) {
        return foodMapper.selectList(new LambdaQueryWrapper<FoodItem>()
                .select(FoodItem::getFoodId)
                .eq(FoodItem::getUserId, userId)
                .in(FoodItem::getPreEntryItemId, preIds)
                .orderByAsc(FoodItem::getPreEntryItemId))
                .stream().map(FoodItem::getFoodId).toList();
    }

    @Override
    public List<Long> activeUsers(YearMonth month, Long cursor, int size) {
        return logMapper.selectObjs(new QueryWrapper<ConsumptionLog>()
                .select("DISTINCT user_id")
                .ge("occurred_at", month.atDay(1).atStartOfDay())
                .lt("occurred_at", month.plusMonths(1).atDay(1).atStartOfDay())
                .gt(cursor != null, "user_id", cursor)
                .orderByAsc("user_id")
                .last("LIMIT " + size))
                .stream().map(value -> ((Number) value).longValue()).toList();
    }

    @Override
    public FlowAggregate aggregateFlows(Long userId, YearMonth month) {
        BigDecimal consumedPortions = ZERO_RATIO;
        BigDecimal wastedPortions = ZERO_RATIO;
        BigDecimal wasteCost = ZERO;
        BigDecimal urgentQueuePortions = ZERO_RATIO;
        BigDecimal savedUrgentPortions = ZERO_RATIO;
        Map<Category, FlowAggregate.CategoryFlow> categories = new EnumMap<>(Category.class);

        if (month != null) {
            LocalDateTime start = month.atDay(1).atStartOfDay();
            LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
            List<ConsumptionLog> monthLogs = logMapper.selectList(new LambdaQueryWrapper<ConsumptionLog>()
                    .eq(ConsumptionLog::getUserId, userId)
                    .ge(ConsumptionLog::getOccurredAt, start)
                    .lt(ConsumptionLog::getOccurredAt, end));

            Set<Long> wasteFoodIds = monthLogs.stream()
                    .filter(l -> l.getActionType() == FlowType.WASTE)
                    .map(ConsumptionLog::getFoodId)
                    .collect(Collectors.toSet());
            Map<Long, String> foodNames = wasteFoodIds.isEmpty() ? Map.of() :
                    foodMapper.selectByIds(wasteFoodIds).stream()
                            .collect(Collectors.toMap(FoodItem::getFoodId, FoodItem::getName, (a, b) -> a));

            Map<Category, BigDecimal[]> catSums = new EnumMap<>(Category.class);
            Map<Category, Map<String, Object[]>> catTop = new EnumMap<>(Category.class);

            for (ConsumptionLog log : monthLogs) {
                BigDecimal portion = log.getPortionRatio();
                BigDecimal[] sums = catSums.computeIfAbsent(log.getCategory(),
                        c -> new BigDecimal[]{ZERO_RATIO, ZERO_RATIO, ZERO});
                if (log.getActionType() == FlowType.CONSUME) {
                    consumedPortions = consumedPortions.add(portion);
                    sums[0] = sums[0].add(portion);
                } else {
                    BigDecimal waste = scale2(log.getWasteAmount());
                    wastedPortions = wastedPortions.add(portion);
                    wasteCost = wasteCost.add(waste);
                    sums[1] = sums[1].add(portion);
                    sums[2] = sums[2].add(waste);
                    String fname = foodNames.getOrDefault(log.getFoodId(), "未知食材");
                    Object[] stat = catTop.computeIfAbsent(log.getCategory(), c -> new HashMap<>())
                            .computeIfAbsent(fname, k -> new Object[]{0, ZERO});
                    stat[0] = (Integer) stat[0] + 1;
                    stat[1] = ((BigDecimal) stat[1]).add(waste);
                }
                if (Boolean.TRUE.equals(log.getWarnedSnapshot())) {
                    urgentQueuePortions = urgentQueuePortions.add(portion);
                    if (log.getActionType() == FlowType.CONSUME
                            && log.getExpireDateSnapshot() != null
                            && !log.getOccurredAt().toLocalDate().isAfter(log.getExpireDateSnapshot())) {
                        savedUrgentPortions = savedUrgentPortions.add(portion);
                    }
                }
            }

            for (var entry : catSums.entrySet()) {
                Category cat = entry.getKey();
                BigDecimal[] sums = entry.getValue();
                List<FlowAggregate.TopWastedItem> topList = catTop.getOrDefault(cat, Map.of()).entrySet().stream()
                        .map(e -> new FlowAggregate.TopWastedItem(
                                e.getKey(), (Integer) e.getValue()[0], (BigDecimal) e.getValue()[1]))
                        .sorted(Comparator.comparingInt(FlowAggregate.TopWastedItem::count).reversed()
                                .thenComparing(FlowAggregate.TopWastedItem::wasteAmount, Comparator.reverseOrder()))
                        .toList();
                categories.put(cat, new FlowAggregate.CategoryFlow(sums[0], sums[1], sums[2], topList));
            }
        }

        Map<Long, FlowAggregate.ConsumptionRate> dictRates = computeDictRates(userId);
        return new FlowAggregate(consumedPortions, wastedPortions, wasteCost,
                urgentQueuePortions, savedUrgentPortions, categories, dictRates);
    }

    private FoodView insertFoodAndLedger(Long userId, Long preEntryItemId, Long dictId, String name,
                                         Category category, StorageZone zone, BigDecimal rawQty, Unit rawUnit,
                                         BigDecimal price, LocalDate purchaseDate, LocalDate expireDate,
                                         LocalDate today) {
        NormalizedQty normalized = normalizeToBase(rawQty, rawUnit);
        StatusResult computed = computeStatus(zone, expireDate, today, configReader.readConfig());

        FoodItem item = new FoodItem();
        item.setUserId(userId);
        item.setPreEntryItemId(preEntryItemId);
        item.setDictId(dictId);
        item.setName(name);
        item.setCategory(category);
        item.setStorageZone(zone);
        item.setQuantity(normalized.quantity());
        item.setInitialQuantity(normalized.quantity());
        item.setUnit(normalized.unit());
        item.setPrice(price);
        item.setPurchaseDate(purchaseDate);
        item.setExpireDate(expireDate);
        item.setStatus(computed.status());
        item.setOverdueDays(computed.overdueDays());
        foodMapper.insert(item);

        Long expenseId = null;
        if (price.compareTo(BigDecimal.ZERO) > 0) {
            ExpenseView exp = ledgerService.record(new ExpenseCommand(
                    userId, item.getFoodId(), preEntryItemId, ItemType.FOOD, category, price, purchaseDate));
            expenseId = exp.expenseId();
        }
        return createdView(item, expenseId, today);
    }

    private FlowView executeDeduction(Long userId, FoodItem item, FlowType actionType, String operationId,
                                      BigDecimal deduct, ErrorCode insufficientCode) {
        BigDecimal scaledDeduct = scale2(deduct);
        String zeroStatus = actionType == FlowType.CONSUME ? FoodStatus.CONSUMED.name() : FoodStatus.DISCARDED.name();
        LocalDateTime now = LocalDateTime.now(clock);
        int affected = foodMapper.deductStock(item.getFoodId(), userId, scaledDeduct, zeroStatus, now);
        if (affected == 0) {
            throw new BizException(insufficientCode);
        }

        FoodItem after = foodMapper.selectById(item.getFoodId());
        boolean depleted = after.getQuantity().compareTo(BigDecimal.ZERO) == 0;
        List<ConsumptionLog> prevLogs = logMapper.selectList(new LambdaQueryWrapper<ConsumptionLog>()
                .eq(ConsumptionLog::getFoodId, item.getFoodId())
                .orderByDesc(ConsumptionLog::getOccurredAt, ConsumptionLog::getLogId));

        BigDecimal portionRatio = computePortionRatio(scaledDeduct, item.getInitialQuantity(), depleted, prevLogs);
        BigDecimal wasteAmount = actionType == FlowType.WASTE
                ? computeWasteAmount(item.getPrice(), portionRatio, depleted, prevLogs)
                : ZERO;
        Integer usedDays = actionType == FlowType.CONSUME
                ? computeUsedDays(item.getPurchaseDate(), now.toLocalDate(), prevLogs)
                : null;
        int householdSize = profileService.getOwned(userId).householdSize();
        boolean warned = item.getStatus() == FoodStatus.NEAR
                || item.getStatus() == FoodStatus.URGENT
                || item.getStatus() == FoodStatus.OVERDUE;

        ConsumptionLog log = new ConsumptionLog();
        log.setUserId(userId);
        log.setFoodId(item.getFoodId());
        log.setDictId(item.getDictId());
        log.setCategory(item.getCategory());
        log.setActionType(actionType);
        log.setQuantity(scaledDeduct);
        log.setPortionRatio(portionRatio);
        log.setWasteAmount(wasteAmount);
        log.setUsedDays(usedDays);
        log.setHouseholdSize(householdSize);
        log.setOperationId(operationId);
        log.setWarnedSnapshot(warned);
        log.setExpireDateSnapshot(item.getExpireDate());
        log.setOccurredAt(now);
        logMapper.insert(log);

        return toFlowView(log, after, actionType == FlowType.WASTE);
    }

    private BigDecimal computePortionRatio(BigDecimal deduct, BigDecimal initialQty,
                                           boolean depleted, List<ConsumptionLog> prevLogs) {
        if (depleted) {
            BigDecimal prevSum = prevLogs.stream()
                    .map(ConsumptionLog::getPortionRatio)
                    .reduce(ZERO_RATIO, BigDecimal::add);
            BigDecimal tail = ONE_RATIO.subtract(prevSum);
            return tail.compareTo(BigDecimal.ZERO) < 0 ? ZERO_RATIO : tail.setScale(4, RoundingMode.HALF_UP);
        }
        return deduct.divide(initialQty, 4, RoundingMode.HALF_UP);
    }

    private BigDecimal computeWasteAmount(BigDecimal price, BigDecimal portionRatio,
                                          boolean depleted, List<ConsumptionLog> prevLogs) {
        if (price == null || price.compareTo(BigDecimal.ZERO) == 0) {
            return ZERO;
        }
        BigDecimal prevWaste = prevLogs.stream()
                .filter(l -> l.getActionType() == FlowType.WASTE)
                .map(ConsumptionLog::getWasteAmount)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal remainingPriceCap = price.subtract(prevWaste);
        if (remainingPriceCap.compareTo(BigDecimal.ZERO) <= 0) {
            return ZERO;
        }
        boolean hasConsume = prevLogs.stream().anyMatch(l -> l.getActionType() == FlowType.CONSUME);
        if (depleted && !hasConsume) {
            return scale2(remainingPriceCap);
        }
        BigDecimal proportional = scale2(price.multiply(portionRatio));
        return proportional.compareTo(remainingPriceCap) > 0 ? scale2(remainingPriceCap) : proportional;
    }

    private int computeUsedDays(LocalDate purchaseDate, LocalDate today, List<ConsumptionLog> prevLogs) {
        LocalDate baseDate = prevLogs.stream()
                .filter(l -> l.getActionType() == FlowType.CONSUME)
                .map(l -> l.getOccurredAt().toLocalDate())
                .findFirst()
                .orElse(purchaseDate);
        long days = ChronoUnit.DAYS.between(baseDate, today);
        return (int) Math.max(1L, days);
    }

    private BigDecimal resolveDailyRate(Long userId, DictionaryView dict) {
        List<ConsumptionLog> logs = logMapper.selectList(new LambdaQueryWrapper<ConsumptionLog>()
                .eq(ConsumptionLog::getUserId, userId)
                .eq(ConsumptionLog::getDictId, dict.dictId())
                .eq(ConsumptionLog::getActionType, FlowType.CONSUME));
        if (logs.size() >= 2) {
            BigDecimal sumQty = BigDecimal.ZERO;
            long sumPersonDays = 0L;
            for (ConsumptionLog l : logs) {
                if (l.getUsedDays() != null && l.getUsedDays() > 0 && l.getHouseholdSize() != null) {
                    sumQty = sumQty.add(l.getQuantity());
                    sumPersonDays += (long) l.getUsedDays() * l.getHouseholdSize();
                }
            }
            if (sumPersonDays > 0 && sumQty.compareTo(BigDecimal.ZERO) > 0) {
                return sumQty.divide(BigDecimal.valueOf(sumPersonDays), 4, RoundingMode.HALF_UP);
            }
        }
        return dict.dailyRatePerPerson();
    }

    private Map<Long, FlowAggregate.ConsumptionRate> computeDictRates(Long userId) {
        List<ConsumptionLog> consumeLogs = logMapper.selectList(new LambdaQueryWrapper<ConsumptionLog>()
                .eq(ConsumptionLog::getUserId, userId)
                .eq(ConsumptionLog::getActionType, FlowType.CONSUME)
                .isNotNull(ConsumptionLog::getDictId));
        if (consumeLogs.isEmpty()) {
            return Map.of();
        }
        Set<Long> foodIds = consumeLogs.stream().map(ConsumptionLog::getFoodId).collect(Collectors.toSet());
        Map<Long, Unit> foodUnits = foodMapper.selectByIds(foodIds).stream()
                .collect(Collectors.toMap(FoodItem::getFoodId, FoodItem::getUnit, (a, b) -> a));

        Map<Long, List<ConsumptionLog>> grouped = consumeLogs.stream()
                .collect(Collectors.groupingBy(ConsumptionLog::getDictId));
        Map<Long, FlowAggregate.ConsumptionRate> result = new HashMap<>();
        for (var entry : grouped.entrySet()) {
            Long dictId = entry.getKey();
            List<ConsumptionLog> logs = entry.getValue();
            Unit unit = foodUnits.get(logs.get(0).getFoodId());
            BigDecimal rate = null;
            if (logs.size() >= 2) {
                BigDecimal sumQty = BigDecimal.ZERO;
                long sumPersonDays = 0L;
                for (ConsumptionLog l : logs) {
                    if (l.getUsedDays() != null && l.getUsedDays() > 0 && l.getHouseholdSize() != null) {
                        sumQty = sumQty.add(l.getQuantity());
                        sumPersonDays += (long) l.getUsedDays() * l.getHouseholdSize();
                    }
                }
                if (sumPersonDays > 0 && sumQty.compareTo(BigDecimal.ZERO) > 0) {
                    rate = sumQty.divide(BigDecimal.valueOf(sumPersonDays), 4, RoundingMode.HALF_UP);
                }
            }
            result.put(dictId, new FlowAggregate.ConsumptionRate(dictId, unit, logs.size(), rate));
        }
        return result;
    }

    private FoodItem requireOwned(Long userId, Long foodId) {
        FoodItem item = foodMapper.selectById(foodId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return item;
    }

    private ConsumptionLog findIdempotentLog(Long userId, FlowType actionType, String operationId, Long foodId) {
        return logMapper.selectOne(new LambdaQueryWrapper<ConsumptionLog>()
                .eq(ConsumptionLog::getUserId, userId)
                .eq(ConsumptionLog::getActionType, actionType)
                .eq(ConsumptionLog::getOperationId, operationId)
                .eq(ConsumptionLog::getFoodId, foodId));
    }

    private static void validateFoodInput(String name, Category category, BigDecimal quantity, Unit unit,
                                          BigDecimal price, StorageZone zone, LocalDate purchaseDate,
                                          LocalDate expireDate, LocalDate today) {
        if (name == null || name.isBlank() || name.trim().length() > 20) {
            throw new BizException(ErrorCode.PARAM_INVALID, "食材名称须为 1～20 字");
        }
        if (category == null || category == Category.HOUSEHOLD) {
            throw new BizException(ErrorCode.PARAM_INVALID, "食材品类必须为食材 10 类之一");
        }
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0 || unit == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "数量必须大于 0 且须指定单位");
        }
        if (price != null && price.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "价格不能为负");
        }
        if (zone == null || purchaseDate == null || expireDate == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "分区、购买日期和过期日期不能为空");
        }
        if (purchaseDate.isAfter(today)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "购买日期不能晚于今天");
        }
        if (!expireDate.isAfter(purchaseDate)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "过期日期必须晚于购买日期");
        }
    }

    private static StatusResult computeStatus(StorageZone zone, LocalDate expireDate,
                                              LocalDate today, ConfigSnapshot cfg) {
        long d = ChronoUnit.DAYS.between(today, expireDate);
        if (d < 0) {
            return new StatusResult(FoodStatus.OVERDUE, (int) -d);
        }
        int urgentDays = zone == StorageZone.FREEZER
                ? cfg.intValue(ConfigSnapshot.FREEZER_URGENT_DAYS)
                : cfg.intValue(ConfigSnapshot.FRIDGE_URGENT_DAYS);
        int nearDays = zone == StorageZone.FREEZER
                ? cfg.intValue(ConfigSnapshot.FREEZER_NEAR_DAYS)
                : cfg.intValue(ConfigSnapshot.FRIDGE_NEAR_DAYS);
        if (d <= urgentDays) {
            return new StatusResult(FoodStatus.URGENT, 0);
        }
        if (d <= nearDays) {
            return new StatusResult(FoodStatus.NEAR, 0);
        }
        return new StatusResult(FoodStatus.NORMAL, 0);
    }

    private static Integer defaultShelfDays(DictionaryView dict, StorageZone zone) {
        if (zone == null) {
            return null;
        }
        return switch (zone) {
            case FRIDGE -> dict.fridgeDefaultDays();
            case FREEZER -> dict.freezerDefaultDays();
            case AMBIENT -> dict.ambientDefaultDays();
        };
    }

    private static String buildEstimateHint(Long remainingDays, Integer estimatedDays, boolean overstock) {
        if (remainingDays == null) {
            return "所选分区无默认保质期，请手动填写过期日期";
        }
        if (remainingDays < 0) {
            return "已过期 " + (-remainingDays) + " 天，请核对过期日期";
        }
        if (overstock) {
            return "预计需要 " + estimatedDays + " 天用完，剩余保质期 " + remainingDays + " 天，建议下次少买一些";
        }
        if (estimatedDays != null) {
            return "按当前居家人数预计约 " + estimatedDays + " 天吃完";
        }
        return "已匹配标准字典，可直接确认或调整保质期";
    }

    private static NormalizedQty normalizeToBase(BigDecimal qty, Unit unit) {
        return switch (unit) {
            case KG -> new NormalizedQty(scale2(qty.multiply(new BigDecimal("1000"))), Unit.G);
            case JIN -> new NormalizedQty(scale2(qty.multiply(new BigDecimal("500"))), Unit.G);
            case L -> new NormalizedQty(scale2(qty.multiply(new BigDecimal("1000"))), Unit.ML);
            default -> new NormalizedQty(scale2(qty), unit);
        };
    }

    private static BigDecimal convertOrThrow(BigDecimal amount, Unit from, Unit to) {
        if (!isConvertible(from, to)) {
            throw new BizException(ErrorCode.UNIT_NOT_CONVERTIBLE);
        }
        return convert(amount, from, to);
    }

    private static boolean isConvertible(Unit u1, Unit u2) {
        if (u1 == u2) {
            return true;
        }
        return (massFactor(u1) != null && massFactor(u2) != null)
                || (volumeFactor(u1) != null && volumeFactor(u2) != null);
    }

    private static BigDecimal convert(BigDecimal amount, Unit from, Unit to) {
        if (from == to) {
            return scale2(amount);
        }
        BigDecimal f1 = massFactor(from) != null ? massFactor(from) : volumeFactor(from);
        BigDecimal f2 = massFactor(to) != null ? massFactor(to) : volumeFactor(to);
        return amount.multiply(f1).divide(f2, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal massFactor(Unit u) {
        return switch (u) {
            case G -> BigDecimal.ONE;
            case JIN -> new BigDecimal("500");
            case KG -> new BigDecimal("1000");
            default -> null;
        };
    }

    private static BigDecimal volumeFactor(Unit u) {
        return switch (u) {
            case ML -> BigDecimal.ONE;
            case L -> new BigDecimal("1000");
            default -> null;
        };
    }

    private static boolean isTerminal(FoodStatus status) {
        return status == FoodStatus.CONSUMED || status == FoodStatus.DISCARDED;
    }

    private static FoodView createdView(FoodItem item, Long expenseId, LocalDate today) {
        FoodView v = new FoodView();
        v.setFoodId(item.getFoodId());
        v.setStatus(item.getStatus());
        v.setRemainingDays((int) ChronoUnit.DAYS.between(today, item.getExpireDate()));
        v.setExpenseId(expenseId);
        return v;
    }

    private static FoodView fullView(FoodItem item, LocalDate today) {
        FoodView v = new FoodView();
        v.setFoodId(item.getFoodId());
        v.setName(item.getName());
        v.setCategory(item.getCategory());
        v.setStorageZone(item.getStorageZone());
        v.setQuantity(scale2(item.getQuantity()));
        v.setInitialQuantity(scale2(item.getInitialQuantity()));
        v.setUnit(item.getUnit());
        v.setPrice(scale2(item.getPrice()));
        v.setPurchaseDate(item.getPurchaseDate());
        v.setExpireDate(item.getExpireDate());
        v.setStatus(item.getStatus());
        v.setRemainingDays((int) ChronoUnit.DAYS.between(today, item.getExpireDate()));
        v.setOverdueDays(item.getOverdueDays());
        return v;
    }

    private static FlowView toFlowView(ConsumptionLog log, FoodItem item, boolean includeWaste) {
        FlowView v = new FlowView();
        v.setLogId(log.getLogId());
        v.setFoodId(item.getFoodId());
        v.setRemainingQuantity(scale2(item.getQuantity()));
        if (includeWaste) {
            v.setWasteAmount(scale2(log.getWasteAmount()));
        }
        v.setStatus(item.getStatus());
        return v;
    }

    private static BigDecimal scale2(BigDecimal v) {
        return v == null ? ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }

    private record StatusResult(FoodStatus status, int overdueDays) {
    }

    private record NormalizedQty(BigDecimal quantity, Unit unit) {
    }
}
