package cn.freshchef.shopping.application;

import cn.freshchef.aichef.api.AiSelectionCommand;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.ShoppingSource;
import cn.freshchef.common.domain.ShoppingStatus;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.common.event.BatchConfirmed;
import cn.freshchef.inventory.api.FlowAggregate.ConsumptionRate;
import cn.freshchef.inventory.api.FoodSnapshot;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.preentry.api.BatchView;
import cn.freshchef.preentry.api.PreEntryService;
import cn.freshchef.preentry.api.ShoppingBatchCommand;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.recipe.api.IngredientPlan;
import cn.freshchef.recipe.api.RecipePlanCommand;
import cn.freshchef.recipe.api.RecipeService;
import cn.freshchef.report.api.AdviceView;
import cn.freshchef.report.api.ReportService;
import cn.freshchef.shopping.api.CheckedSyncCommand;
import cn.freshchef.shopping.api.FromRecipesCommand;
import cn.freshchef.shopping.api.FromRecipesResult;
import cn.freshchef.shopping.api.ShoppingCommand;
import cn.freshchef.shopping.api.ShoppingListResult;
import cn.freshchef.shopping.api.ShoppingService;
import cn.freshchef.shopping.api.ShoppingTransferCommand;
import cn.freshchef.shopping.api.ShoppingUpdateCommand;
import cn.freshchef.shopping.api.ShoppingView;
import cn.freshchef.shopping.api.SyncResult;
import cn.freshchef.shopping.domain.ShoppingItem;
import cn.freshchef.shopping.domain.ShoppingItemRecipe;
import cn.freshchef.shopping.infrastructure.ShoppingItemMapper;
import cn.freshchef.shopping.infrastructure.ShoppingItemRecipeMapper;
import cn.freshchef.sysadmin.api.DictionaryView;
import cn.freshchef.sysadmin.api.SystemAdminService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 采购清单服务（详细设计 4.3.2、6.9）。 */
@Service
public class ShoppingServiceImpl implements ShoppingService {

    private final ShoppingItemMapper itemMapper;
    private final ShoppingItemRecipeMapper recipeMapper;
    private final SystemAdminService sysadminService;
    private final RecipeService recipeService;
    private final InventoryService inventoryService;
    private final ProfileService profileService;
    private final ReportService reportService;
    private final PreEntryService preEntryService;
    private final Clock clock;

    public ShoppingServiceImpl(ShoppingItemMapper itemMapper, ShoppingItemRecipeMapper recipeMapper,
                               SystemAdminService sysadminService, RecipeService recipeService,
                               InventoryService inventoryService, ProfileService profileService,
                               ReportService reportService, PreEntryService preEntryService, Clock clock) {
        this.itemMapper = itemMapper;
        this.recipeMapper = recipeMapper;
        this.sysadminService = sysadminService;
        this.recipeService = recipeService;
        this.inventoryService = inventoryService;
        this.profileService = profileService;
        this.reportService = reportService;
        this.preEntryService = preEntryService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public FromRecipesResult addFromRecipes(Actor actor, FromRecipesCommand cmd) {
        if (cmd == null || cmd.getRecipes() == null || cmd.getRecipes().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请至少选择一道菜谱");
        }
        ShoppingSource source = cmd.getSource() == null ? ShoppingSource.RECIPE : cmd.getSource();
        if (source != ShoppingSource.RECIPE && source != ShoppingSource.MATCH_GAP) {
            throw new BizException(ErrorCode.PARAM_INVALID, "来源仅支持 RECIPE 或 MATCH_GAP");
        }
        boolean deductStock = Boolean.TRUE.equals(cmd.getDeductStock());

        List<StockSlot> stockPool = new ArrayList<>();
        if (deductStock) {
            for (FoodSnapshot snap : inventoryService.listAvailable(actor.userId())) {
                if ((snap.status() == FoodStatus.NORMAL
                        || snap.status() == FoodStatus.NEAR
                        || snap.status() == FoodStatus.URGENT)
                        && snap.quantity() != null
                        && snap.quantity().compareTo(BigDecimal.ZERO) > 0) {
                    stockPool.add(new StockSlot(snap.dictId(), snap.name(), snap.quantity(), snap.unit()));
                }
            }
        }

        List<ShoppingItem> activeItems = new ArrayList<>(itemMapper.selectList(
                new LambdaQueryWrapper<ShoppingItem>()
                        .eq(ShoppingItem::getUserId, actor.userId())
                        .in(ShoppingItem::getBuyStatus, ShoppingStatus.TO_BUY, ShoppingStatus.BOUGHT)
                        .orderByAsc(ShoppingItem::getItemId)));

        Map<Long, ShoppingView> touched = new LinkedHashMap<>();
        Set<String> skipped = new LinkedHashSet<>();

        for (FromRecipesCommand.RecipeSelection sel : cmd.getRecipes()) {
            RecipePlanCommand planCmd = new RecipePlanCommand();
            planCmd.setRecipeId(sel.getRecipeId());
            planCmd.setServings(sel.getServings());
            IngredientPlan plan = recipeService.ingredients(actor.userId(), planCmd);

            for (IngredientPlan.Item ing : plan.items()) {
                String name = ing.name().trim();
                Long dictId = ing.dictId();
                if (dictId == null) {
                    dictId = sysadminService.match(name).map(d -> d.dictId()).orElse(null);
                }

                // 适量配料：只判断冰箱是否存在，不缩放、不合并定量
                if (ing.quantity() == null || ing.unit() == null) {
                    if (deductStock && hasAnyStock(dictId, name, stockPool)) {
                        skipped.add(name);
                        continue;
                    }
                    List<ShoppingItem> sameNameItems = findMatchingItems(dictId, name, activeItems);
                    ShoppingItem mergeTarget = sameNameItems.stream()
                            .filter(it -> it.getQuantity() == null && it.getUnit() == null)
                            .findFirst()
                            .orElse(null);
                    if (mergeTarget != null) {
                        upsertContribution(actor.userId(), mergeTarget.getItemId(), sel.getRecipeId(), null);
                        touched.put(mergeTarget.getItemId(),
                                fromRecipeView(mergeTarget.getItemId(), mergeTarget.getIngredientName(),
                                        null, null, true));
                    } else {
                        if (!sameNameItems.isEmpty()) {
                            skipped.add(name);
                        }
                        ShoppingItem created = createShoppingItem(actor.userId(), dictId, name, null, null, source);
                        activeItems.add(created);
                        upsertContribution(actor.userId(), created.getItemId(), sel.getRecipeId(), null);
                        touched.put(created.getItemId(),
                                fromRecipeView(created.getItemId(), created.getIngredientName(),
                                        null, null, false));
                    }
                    continue;
                }

                // 定量配料：按需扣除库存，再按可换算单位合并
                BigDecimal needQty = ing.quantity();
                Unit needUnit = ing.unit();
                if (deductStock) {
                    needQty = deductFromStockPool(dictId, name, needQty, needUnit, stockPool);
                    if (needQty.compareTo(BigDecimal.ZERO) <= 0) {
                        skipped.add(name);
                        continue;
                    }
                }
                needQty = needQty.setScale(2, RoundingMode.HALF_UP);

                List<ShoppingItem> sameNameItems = findMatchingItems(dictId, name, activeItems);
                ShoppingItem mergeTarget = null;
                for (ShoppingItem candidate : sameNameItems) {
                    if (canMerge(candidate.getQuantity(), candidate.getUnit(), needQty, needUnit)) {
                        mergeTarget = candidate;
                        break;
                    }
                }

                if (mergeTarget != null) {
                    BigDecimal added = convert(needQty, needUnit, mergeTarget.getUnit());
                    BigDecimal mergedQty = mergeTarget.getQuantity().add(added).setScale(2, RoundingMode.HALF_UP);
                    itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                            .eq(ShoppingItem::getItemId, mergeTarget.getItemId())
                            .set(ShoppingItem::getQuantity, mergedQty));
                    mergeTarget.setQuantity(mergedQty);
                    upsertContribution(actor.userId(), mergeTarget.getItemId(), sel.getRecipeId(), added);
                    touched.put(mergeTarget.getItemId(),
                            fromRecipeView(mergeTarget.getItemId(), mergeTarget.getIngredientName(),
                                    mergedQty, mergeTarget.getUnit(), true));
                } else {
                    if (!sameNameItems.isEmpty()) {
                        skipped.add(name);
                    }
                    ShoppingItem created = createShoppingItem(actor.userId(), dictId, name, needQty, needUnit, source);
                    activeItems.add(created);
                    upsertContribution(actor.userId(), created.getItemId(), sel.getRecipeId(), needQty);
                    touched.put(created.getItemId(),
                            fromRecipeView(created.getItemId(), created.getIngredientName(),
                                    needQty, needUnit, false));
                }
            }
        }

        return new FromRecipesResult(new ArrayList<>(touched.values()), new ArrayList<>(skipped));
    }

    @Override
    public List<ShoppingView> addFromAi(Actor actor, AiSelectionCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.addFromAi");
    }

    @Override
    @Transactional
    public ShoppingView saveManual(Actor actor, ShoppingCommand cmd) {
        validateQuantityAndUnit(cmd.getQuantity(), cmd.getUnit());
        String name = cmd.getIngredientName().trim();
        List<ShoppingItem> candidates = itemMapper.selectList(new LambdaQueryWrapper<ShoppingItem>()
                .eq(ShoppingItem::getUserId, actor.userId())
                .eq(ShoppingItem::getIngredientName, name)
                .in(ShoppingItem::getBuyStatus, ShoppingStatus.TO_BUY, ShoppingStatus.BOUGHT)
                .orderByAsc(ShoppingItem::getItemId));
        for (ShoppingItem existing : candidates) {
            if (canMerge(existing.getQuantity(), existing.getUnit(), cmd.getQuantity(), cmd.getUnit())) {
                BigDecimal mergedQty = existing.getQuantity() == null
                        ? null
                        : existing.getQuantity().add(convert(cmd.getQuantity(), cmd.getUnit(), existing.getUnit()));
                if (mergedQty != null) {
                    itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                            .eq(ShoppingItem::getItemId, existing.getItemId())
                            .set(ShoppingItem::getQuantity, mergedQty));
                }
                return manualView(existing.getItemId(), true, mergedQty, existing.getUnit());
            }
        }
        ShoppingItem created = new ShoppingItem();
        created.setUserId(actor.userId());
        created.setIngredientName(name);
        created.setDictId(sysadminService.match(name).map(d -> d.dictId()).orElse(null));
        created.setQuantity(cmd.getQuantity() == null ? null : cmd.getQuantity().setScale(2, RoundingMode.HALF_UP));
        created.setUnit(cmd.getUnit());
        created.setBuyStatus(ShoppingStatus.TO_BUY);
        created.setSource(ShoppingSource.MANUAL);
        itemMapper.insert(created);
        return manualView(created.getItemId(), false, created.getQuantity(), created.getUnit());
    }

    @Override
    public ShoppingListResult list(Actor actor, boolean includeStocked) {
        Long userId = actor.userId();
        int household = profileService.getOwned(userId).householdSize();
        YearMonth month = YearMonth.now(clock);
        List<ShoppingItem> items = itemMapper.selectList(new LambdaQueryWrapper<ShoppingItem>()
                .eq(ShoppingItem::getUserId, userId)
                .ne(ShoppingItem::getBuyStatus, ShoppingStatus.REMOVED)
                .ne(!includeStocked, ShoppingItem::getBuyStatus, ShoppingStatus.STOCKED)
                .orderByAsc(ShoppingItem::getItemId));
        if (items.isEmpty()) {
            return new ShoppingListResult(household, month.toString(), List.of());
        }
        var recipes = contributions(userId, items);
        var rates = inventoryService.aggregateFlows(userId, month).dictRates();
        List<AdviceView> advices = reportService.advice(userId, month);
        List<ShoppingListResult.Item> result = new ArrayList<>();
        for (ShoppingItem item : items) {
            DictionaryView dict = sysadminService.match(item.getIngredientName()).orElse(null);
            Integer shelf = dict == null || dict.defaultZone() == null ? null : switch (dict.defaultZone()) {
                case FRIDGE -> dict.fridgeDefaultDays();
                case FREEZER -> dict.freezerDefaultDays();
                case AMBIENT -> dict.ambientDefaultDays();
            };
            Integer days = dict == null ? null : estimatedDays(item, dict, rates.get(dict.dictId()), household);
            String hint = shelf == null ? "缺少保质期参考" : days == null ? "缺少耗速参考" : null;
            var advice = dict == null ? null : advices.stream().filter(a -> a.getCategory() == dict.category())
                    .findFirst().map(a -> new ShoppingListResult.Advice(a.getAdviceId(), a.getFactor(),
                            a.getStatus(), a.getDefaultChecked())).orElse(null);
            result.add(new ShoppingListResult.Item(item.getItemId(), item.getIngredientName(), item.getQuantity(),
                    item.getUnit(), item.getBuyStatus(), item.getSource(), recipes.getOrDefault(item.getItemId(), List.of()),
                    days, shelf, days != null && shelf != null && days > shelf, hint, advice));
        }
        return new ShoppingListResult(household, month.toString(), result);
    }

    private static Integer estimatedDays(ShoppingItem item, DictionaryView dict, ConsumptionRate history, int household) {
        boolean useHistory = history != null && history.sampleCount() >= 2;
        BigDecimal rate = useHistory ? history.dailyRatePerPerson() : dict.dailyRatePerPerson();
        Unit base = useHistory ? history.baseUnit() : dict.baseUnit();
        if (rate == null || rate.signum() <= 0 || !canMerge(item.getQuantity(), item.getUnit(), rate, base)) {
            return null;
        }
        BigDecimal quantity = convert(item.getQuantity(), item.getUnit(), base);
        return quantity.divide(rate.multiply(BigDecimal.valueOf(household)), 0, RoundingMode.CEILING).intValue();
    }

    private Map<Long, List<ShoppingListResult.Recipe>> contributions(Long userId, List<ShoppingItem> items) {
        List<ShoppingItemRecipe> links = recipeMapper.selectList(new LambdaQueryWrapper<ShoppingItemRecipe>()
                .eq(ShoppingItemRecipe::getUserId, userId)
                .in(ShoppingItemRecipe::getShoppingItemId, items.stream().map(ShoppingItem::getItemId).toList())
                .orderByAsc(ShoppingItemRecipe::getRecipeId));
        Map<Long, String> titles = new LinkedHashMap<>();
        Map<Long, List<ShoppingListResult.Recipe>> result = new LinkedHashMap<>();
        for (ShoppingItemRecipe link : links) {
            Long id = link.getRecipeId();
            if (!titles.containsKey(id)) {
                RecipePlanCommand cmd = new RecipePlanCommand();
                cmd.setRecipeId(id);
                try {
                    titles.put(id, recipeService.ingredients(userId, cmd).title());
                } catch (BizException e) {
                    if (e.getErrorCode() != ErrorCode.RECIPE_NOT_FOUND) {
                        throw e;
                    }
                    titles.put(id, null);
                }
            }
            result.computeIfAbsent(link.getShoppingItemId(), key -> new ArrayList<>())
                    .add(new ShoppingListResult.Recipe(id, titles.get(id), link.getContributionQuantity()));
        }
        return result;
    }

    @Override
    @Transactional
    public SyncResult syncChecked(Actor actor, CheckedSyncCommand cmd) {
        List<SyncResult.ItemResult> results = new ArrayList<>();
        for (CheckedSyncCommand.CheckedChange change : cmd.getChanges()) {
            ShoppingItem item = itemMapper.selectById(change.getItemId());
            if (item == null || !actor.userId().equals(item.getUserId())) {
                results.add(new SyncResult.ItemResult(change.getItemId(), false, null));
                continue;
            }
            if (item.getBuyStatus() == ShoppingStatus.TO_BUY || item.getBuyStatus() == ShoppingStatus.BOUGHT) {
                ShoppingStatus target = Boolean.TRUE.equals(change.getChecked())
                        ? ShoppingStatus.BOUGHT
                        : ShoppingStatus.TO_BUY;
                if (item.getBuyStatus() != target) {
                    itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                            .eq(ShoppingItem::getItemId, item.getItemId())
                            .set(ShoppingItem::getBuyStatus, target));
                }
                results.add(new SyncResult.ItemResult(item.getItemId(), true, target));
            } else {
                results.add(new SyncResult.ItemResult(item.getItemId(), false, item.getBuyStatus()));
            }
        }
        return new SyncResult(results);
    }

    @Override
    @Transactional
    public ShoppingView updateItem(Actor actor, ShoppingUpdateCommand cmd) {
        ShoppingItem item = itemMapper.selectById(cmd.getItemId());
        if (item == null || !actor.userId().equals(item.getUserId())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (cmd.isRemove()) {
            if (item.getBuyStatus() != ShoppingStatus.REMOVED) {
                itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                        .eq(ShoppingItem::getItemId, item.getItemId())
                        .set(ShoppingItem::getBuyStatus, ShoppingStatus.REMOVED));
                recipeMapper.delete(new LambdaQueryWrapper<ShoppingItemRecipe>()
                        .eq(ShoppingItemRecipe::getShoppingItemId, item.getItemId()));
            }
            return null;
        }
        validateQuantityAndUnit(cmd.getQuantity(), cmd.getUnit());
        if (item.getBuyStatus() != ShoppingStatus.TO_BUY && item.getBuyStatus() != ShoppingStatus.BOUGHT) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        BigDecimal newQty = cmd.getQuantity() == null ? null : cmd.getQuantity().setScale(2, RoundingMode.HALF_UP);
        itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                .eq(ShoppingItem::getItemId, item.getItemId())
                .set(ShoppingItem::getQuantity, newQty)
                .set(ShoppingItem::getUnit, cmd.getUnit()));
        ShoppingView view = new ShoppingView();
        view.setItemId(item.getItemId());
        view.setQuantity(newQty);
        view.setUnit(cmd.getUnit());
        return view;
    }

    @Override
    @Transactional
    public BatchView transfer(Actor actor, ShoppingTransferCommand cmd) {
        Set<Long> ids = new LinkedHashSet<>(cmd.itemIds());
        List<ShoppingItem> items = itemMapper.selectList(new LambdaQueryWrapper<ShoppingItem>()
                .eq(ShoppingItem::getUserId, actor.userId())
                .in(ShoppingItem::getItemId, ids)
                .orderByAsc(ShoppingItem::getItemId).last("FOR UPDATE"));
        if (items.size() != ids.size()) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        List<ShoppingBatchCommand.ItemSnapshot> snapshots = new ArrayList<>();
        for (ShoppingItem item : items) {
            if (item.getBuyStatus() != ShoppingStatus.BOUGHT || item.getPreEntryBatchId() != null) {
                throw new BizException(ErrorCode.SHOPPING_TRANSFER_INVALID);
            }
            var snapshot = new ShoppingBatchCommand.ItemSnapshot();
            snapshot.setItemId(item.getItemId());
            snapshot.setIngredientName(item.getIngredientName());
            snapshot.setQuantity(item.getQuantity());
            snapshot.setUnit(item.getUnit());
            snapshots.add(snapshot);
        }
        ShoppingBatchCommand command = new ShoppingBatchCommand();
        command.setUserId(actor.userId());
        command.setItems(snapshots);
        BatchView batch = preEntryService.fromShopping(command);
        itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                .eq(ShoppingItem::getUserId, actor.userId())
                .in(ShoppingItem::getItemId, ids)
                .set(ShoppingItem::getPreEntryBatchId, batch.getBatchId()));
        return batch;
    }

    @Override
    @EventListener
    @Transactional
    public void onBatchConfirmed(BatchConfirmed event) {
        List<Long> confirmed = event.sourceItemIds();
        if (!confirmed.isEmpty()) {
            itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                    .eq(ShoppingItem::getUserId, event.userId())
                    .eq(ShoppingItem::getPreEntryBatchId, event.batchId())
                    .in(ShoppingItem::getItemId, confirmed)
                    .in(ShoppingItem::getBuyStatus, ShoppingStatus.TO_BUY, ShoppingStatus.BOUGHT)
                    .set(ShoppingItem::getBuyStatus, ShoppingStatus.STOCKED));
        }
        // 删除预录入条目不会删除采购项。整批删空时释放本批的全部关联。
        itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                .eq(ShoppingItem::getUserId, event.userId())
                .eq(ShoppingItem::getPreEntryBatchId, event.batchId())
                .notIn(!confirmed.isEmpty(), ShoppingItem::getItemId, confirmed)
                .set(ShoppingItem::getPreEntryBatchId, null));
    }

    @Override
    @Transactional
    public List<ShoppingView> removeRecipe(Actor actor, Long recipeId) {
        List<ShoppingItemRecipe> links = recipeMapper.selectList(new LambdaQueryWrapper<ShoppingItemRecipe>()
                .eq(ShoppingItemRecipe::getUserId, actor.userId())
                .eq(ShoppingItemRecipe::getRecipeId, recipeId)
                .orderByAsc(ShoppingItemRecipe::getShoppingItemId));
        List<ShoppingView> affected = new ArrayList<>();
        for (ShoppingItemRecipe link : links) {
            ShoppingItem item = itemMapper.selectById(link.getShoppingItemId());
            recipeMapper.deleteById(link.getId());
            if (item == null || !actor.userId().equals(item.getUserId())) {
                continue;
            }
            if (item.getBuyStatus() != ShoppingStatus.TO_BUY && item.getBuyStatus() != ShoppingStatus.BOUGHT) {
                continue;
            }
            ShoppingView view = new ShoppingView();
            view.setItemId(item.getItemId());
            if (item.getQuantity() != null && link.getContributionQuantity() != null) {
                BigDecimal next = item.getQuantity().subtract(link.getContributionQuantity());
                if (next.compareTo(BigDecimal.ZERO) <= 0) {
                    next = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                } else {
                    next = next.setScale(2, RoundingMode.HALF_UP);
                }
                itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                        .eq(ShoppingItem::getItemId, item.getItemId())
                        .set(ShoppingItem::getQuantity, next));
                view.setQuantity(next);
                view.setZero(next.compareTo(BigDecimal.ZERO) == 0);
            } else {
                long remainingLinks = recipeMapper.selectCount(new LambdaQueryWrapper<ShoppingItemRecipe>()
                        .eq(ShoppingItemRecipe::getShoppingItemId, item.getItemId()));
                view.setQuantity(item.getQuantity());
                view.setZero(remainingLinks == 0 && item.getSource() != ShoppingSource.MANUAL);
            }
            affected.add(view);
        }
        return affected;
    }

    private static void validateQuantityAndUnit(BigDecimal quantity, Unit unit) {
        if ((quantity == null) != (unit == null)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "数量与单位须同时填写或同时留空");
        }
    }

    private static boolean canMerge(BigDecimal q1, Unit u1, BigDecimal q2, Unit u2) {
        if (q1 == null && q2 == null) {
            return true;
        }
        if (q1 == null || q2 == null || u1 == null || u2 == null) {
            return false;
        }
        if (u1 == u2) {
            return true;
        }
        return (massFactor(u1) != null && massFactor(u2) != null)
                || (volumeFactor(u1) != null && volumeFactor(u2) != null);
    }

    private static BigDecimal convert(BigDecimal amount, Unit from, Unit to) {
        if (from == to) {
            return amount.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal fromFactor = massFactor(from) != null ? massFactor(from) : volumeFactor(from);
        BigDecimal toFactor = massFactor(to) != null ? massFactor(to) : volumeFactor(to);
        return amount.multiply(fromFactor).divide(toFactor, 2, RoundingMode.HALF_UP);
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

    private ShoppingItem createShoppingItem(Long userId, Long dictId, String name,
                                            BigDecimal quantity, Unit unit, ShoppingSource source) {
        ShoppingItem created = new ShoppingItem();
        created.setUserId(userId);
        created.setDictId(dictId);
        created.setIngredientName(name);
        created.setQuantity(quantity);
        created.setUnit(unit);
        created.setBuyStatus(ShoppingStatus.TO_BUY);
        created.setSource(source);
        itemMapper.insert(created);
        return created;
    }

    private void upsertContribution(Long userId, Long shoppingItemId, Long recipeId, BigDecimal added) {
        ShoppingItemRecipe existing = recipeMapper.selectOne(new LambdaQueryWrapper<ShoppingItemRecipe>()
                .eq(ShoppingItemRecipe::getShoppingItemId, shoppingItemId)
                .eq(ShoppingItemRecipe::getRecipeId, recipeId));
        if (existing == null) {
            ShoppingItemRecipe link = new ShoppingItemRecipe();
            link.setUserId(userId);
            link.setShoppingItemId(shoppingItemId);
            link.setRecipeId(recipeId);
            link.setContributionQuantity(added);
            recipeMapper.insert(link);
        } else if (added != null) {
            BigDecimal base = existing.getContributionQuantity() == null
                    ? BigDecimal.ZERO
                    : existing.getContributionQuantity();
            BigDecimal next = base.add(added).setScale(2, RoundingMode.HALF_UP);
            recipeMapper.update(null, new LambdaUpdateWrapper<ShoppingItemRecipe>()
                    .eq(ShoppingItemRecipe::getId, existing.getId())
                    .set(ShoppingItemRecipe::getContributionQuantity, next));
        }
    }

    private static boolean hasAnyStock(Long dictId, String name, List<StockSlot> stockPool) {
        for (StockSlot slot : stockPool) {
            if (slot.remainingQty.compareTo(BigDecimal.ZERO) > 0 && matchesKey(dictId, name, slot.dictId, slot.name)) {
                return true;
            }
        }
        return false;
    }

    private static BigDecimal deductFromStockPool(Long dictId, String name, BigDecimal needQty,
                                                  Unit needUnit, List<StockSlot> stockPool) {
        BigDecimal remainingNeed = needQty;
        for (StockSlot slot : stockPool) {
            if (remainingNeed.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            if (slot.remainingQty.compareTo(BigDecimal.ZERO) <= 0
                    || !matchesKey(dictId, name, slot.dictId, slot.name)
                    || !canMerge(slot.remainingQty, slot.unit, remainingNeed, needUnit)) {
                continue;
            }
            BigDecimal availInNeedUnit = convert(slot.remainingQty, slot.unit, needUnit);
            if (availInNeedUnit.compareTo(remainingNeed) >= 0) {
                BigDecimal usedInSlotUnit = convert(remainingNeed, needUnit, slot.unit);
                slot.remainingQty = slot.remainingQty.subtract(usedInSlotUnit).max(BigDecimal.ZERO);
                remainingNeed = BigDecimal.ZERO;
            } else {
                remainingNeed = remainingNeed.subtract(availInNeedUnit);
                slot.remainingQty = BigDecimal.ZERO;
            }
        }
        return remainingNeed.max(BigDecimal.ZERO);
    }

    private static List<ShoppingItem> findMatchingItems(Long dictId, String name, List<ShoppingItem> activeItems) {
        List<ShoppingItem> matched = new ArrayList<>();
        for (ShoppingItem item : activeItems) {
            if (matchesKey(dictId, name, item.getDictId(), item.getIngredientName())) {
                matched.add(item);
            }
        }
        return matched;
    }

    private static boolean matchesKey(Long dictId1, String name1, Long dictId2, String name2) {
        if (dictId1 != null && dictId2 != null) {
            return dictId1.equals(dictId2);
        }
        String n1 = name1 == null ? null : name1.trim().toLowerCase(Locale.ROOT);
        String n2 = name2 == null ? null : name2.trim().toLowerCase(Locale.ROOT);
        return n1 != null && !n1.isEmpty() && n1.equals(n2);
    }

    private static ShoppingView fromRecipeView(Long itemId, String ingredientName, BigDecimal quantity,
                                               Unit unit, boolean merged) {
        ShoppingView v = new ShoppingView();
        v.setItemId(itemId);
        v.setIngredientName(ingredientName);
        v.setQuantity(quantity);
        v.setUnit(unit);
        v.setMerged(merged);
        return v;
    }

    private static final class StockSlot {
        private final Long dictId;
        private final String name;
        private BigDecimal remainingQty;
        private final Unit unit;

        private StockSlot(Long dictId, String name, BigDecimal remainingQty, Unit unit) {
            this.dictId = dictId;
            this.name = name;
            this.remainingQty = remainingQty;
            this.unit = unit;
        }
    }

    private static ShoppingView manualView(Long itemId, boolean merged, BigDecimal quantity, Unit unit) {
        ShoppingView v = new ShoppingView();
        v.setItemId(itemId);
        v.setMerged(merged);
        v.setQuantity(quantity);
        v.setUnit(unit);
        return v;
    }
}
