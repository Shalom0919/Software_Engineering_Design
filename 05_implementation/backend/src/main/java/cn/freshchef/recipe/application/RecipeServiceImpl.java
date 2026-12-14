package cn.freshchef.recipe.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.AuditCommand;
import cn.freshchef.common.api.AuditWriter;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.AuditStatus;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.RecipeSource;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.inventory.api.DeductionPlan;
import cn.freshchef.inventory.api.FlowView;
import cn.freshchef.inventory.api.FoodSnapshot;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.profile.api.ProfileView;
import cn.freshchef.recipe.api.AuditRecipeCommand;
import cn.freshchef.recipe.api.IngredientPlan;
import cn.freshchef.recipe.api.MatchQuery;
import cn.freshchef.recipe.api.MatchView;
import cn.freshchef.recipe.api.OfficialRecipeCommand;
import cn.freshchef.recipe.api.RecipeConsumeCommand;
import cn.freshchef.recipe.api.RecipeDraftCommand;
import cn.freshchef.recipe.api.RecipePlanCommand;
import cn.freshchef.recipe.api.RecipeQuery;
import cn.freshchef.recipe.api.RecipeService;
import cn.freshchef.recipe.api.RecipeStatusCommand;
import cn.freshchef.recipe.api.RecipeView;
import cn.freshchef.recipe.api.TipCommand;
import cn.freshchef.recipe.api.TipQuery;
import cn.freshchef.recipe.api.TipView;
import cn.freshchef.recipe.domain.FreshnessTip;
import cn.freshchef.recipe.domain.Recipe;
import cn.freshchef.recipe.domain.RecipeIngredient;
import cn.freshchef.recipe.infrastructure.FreshnessTipMapper;
import cn.freshchef.recipe.infrastructure.RecipeIngredientMapper;
import cn.freshchef.recipe.infrastructure.RecipeMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 菜谱与保鲜常识服务（详细设计 4.3.1）。 */
@Service
public class RecipeServiceImpl implements RecipeService {

    private final RecipeMapper recipeMapper;
    private final RecipeIngredientMapper ingredientMapper;
    private final FreshnessTipMapper tipMapper;
    private final ProfileService profileService;
    private final InventoryService inventoryService;
    private final AuditWriter auditWriter;

    public RecipeServiceImpl(RecipeMapper recipeMapper, RecipeIngredientMapper ingredientMapper,
                             FreshnessTipMapper tipMapper, ProfileService profileService,
                             InventoryService inventoryService, AuditWriter auditWriter) {
        this.recipeMapper = recipeMapper;
        this.ingredientMapper = ingredientMapper;
        this.tipMapper = tipMapper;
        this.profileService = profileService;
        this.inventoryService = inventoryService;
        this.auditWriter = auditWriter;
    }

    @Override
    public Page<RecipeView> browse(RecipeQuery query) {
        if (query.getRecipeId() != null) {
            return Page.of(List.of(loadPublicDetail(query)), 1);
        }
        String kw = trimToNull(query.getKeyword());
        String tag = trimToNull(query.getTag());
        LambdaQueryWrapper<Recipe> wrapper = new LambdaQueryWrapper<>();
        if (query.isAdminView()) {
            wrapper.like(kw != null, Recipe::getTitle, kw)
                    .eq(query.getSource() != null, Recipe::getSource, query.getSource())
                    .eq(query.getAuditStatus() != null, Recipe::getAuditStatus, query.getAuditStatus())
                    .orderByDesc(Recipe::getUpdatedAt, Recipe::getRecipeId);
        } else {
            wrapper.eq(Recipe::getAuditStatus, AuditStatus.PUBLISHED)
                    .eq(query.getFeatured() != null, Recipe::getIsFeatured, query.getFeatured())
                    .like(tag != null, Recipe::getTags, tag == null ? null : "\"" + tag + "\"");
            if (kw != null) {
                List<Long> matchedIds = ingredientMapper.selectList(
                                new LambdaQueryWrapper<RecipeIngredient>().like(RecipeIngredient::getName, kw))
                        .stream().map(RecipeIngredient::getRecipeId).distinct().toList();
                wrapper.and(w -> {
                    w.like(Recipe::getTitle, kw);
                    if (!matchedIds.isEmpty()) {
                        w.or().in(Recipe::getRecipeId, matchedIds);
                    }
                });
            }
            wrapper.orderByDesc(Recipe::getIsFeatured, Recipe::getRecipeId);
        }
        var page = recipeMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(query.getPage(), query.getSize()),
                wrapper);
        Map<Long, List<RecipeIngredient>> ingredients = query.isAdminView()
                ? ingredientsByRecipe(page.getRecords()) : Map.of();
        List<RecipeView> list = page.getRecords().stream()
                .map(r -> query.isAdminView()
                        ? toAdminCard(r, ingredients.getOrDefault(r.getRecipeId(), List.of())) : toPublicCard(r))
                .toList();
        return Page.of(list, page.getTotal());
    }

    private Map<Long, List<RecipeIngredient>> ingredientsByRecipe(List<Recipe> recipes) {
        if (recipes.isEmpty()) {
            return Map.of();
        }
        return ingredientMapper.selectList(new LambdaQueryWrapper<RecipeIngredient>()
                        .in(RecipeIngredient::getRecipeId, recipes.stream().map(Recipe::getRecipeId).toList())
                        .orderByAsc(RecipeIngredient::getId))
                .stream().collect(Collectors.groupingBy(RecipeIngredient::getRecipeId));
    }

    @Override
    public List<MatchView> match(Long userId, MatchQuery query) {
        List<FoodSnapshot> validStock = loadValidStock(userId);
        if (validStock.isEmpty()) {
            return List.of();
        }
        boolean hasSelectedIds = query != null && query.getFoodIds() != null && !query.getFoodIds().isEmpty();
        List<FoodSnapshot> selectedPool;
        if (hasSelectedIds) {
            Set<Long> idSet = Set.copyOf(query.getFoodIds());
            selectedPool = validStock.stream().filter(s -> idSet.contains(s.foodId())).toList();
            if (selectedPool.isEmpty()) {
                return List.of();
            }
        } else {
            selectedPool = validStock;
        }

        ProfileView profile = profileService.getOwned(userId);
        List<String> allergies = profile.allergies() == null ? List.of() : profile.allergies().stream()
                .map(RecipeServiceImpl::trimToNull)
                .filter(s -> s != null)
                .map(s -> s.toLowerCase(Locale.ROOT))
                .toList();

        LambdaQueryWrapper<Recipe> wrapper = new LambdaQueryWrapper<Recipe>()
                .eq(Recipe::getAuditStatus, AuditStatus.PUBLISHED)
                .le(query != null && query.getMaxMinutes() != null, Recipe::getCookTimeMinutes,
                        query == null ? null : query.getMaxMinutes())
                .orderByAsc(Recipe::getRecipeId);
        List<Recipe> published = recipeMapper.selectList(wrapper);
        if (published.isEmpty()) {
            return List.of();
        }

        Map<Long, List<RecipeIngredient>> ingByRecipe = ingredientsByRecipe(published);

        // 去重所选食材键，避免同名多批次导致 ALL 判定重复计数
        List<FoodSnapshot> distinctSelected = new ArrayList<>();
        Set<String> seenSelectedKeys = new LinkedHashSet<>();
        for (FoodSnapshot snap : selectedPool) {
            if (seenSelectedKeys.add(stockKey(snap))) {
                distinctSelected.add(snap);
            }
        }

        List<ScoredMatch> evaluated = new ArrayList<>();
        for (Recipe recipe : published) {
            List<RecipeIngredient> allIngs = ingByRecipe.getOrDefault(recipe.getRecipeId(), List.of());
            if (allIngs.isEmpty() || containsAllergy(allIngs, allergies)) {
                continue;
            }
            List<RecipeIngredient> mainIngs = allIngs.stream()
                    .filter(i -> Boolean.TRUE.equals(i.getMainIngredient()))
                    .toList();
            if (mainIngs.isEmpty()) {
                mainIngs = allIngs;
            }

            int hitCount = 0;
            BigDecimal weightedHits = BigDecimal.ZERO;
            List<String> urgentHits = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            for (RecipeIngredient ing : mainIngs) {
                List<FoodSnapshot> matched = findMatchingSnapshots(ing, validStock);
                if (!matched.isEmpty()) {
                    hitCount++;
                    boolean urgent = matched.stream().anyMatch(RecipeServiceImpl::isUrgentOrNear);
                    if (urgent) {
                        weightedHits = weightedHits.add(new BigDecimal("1.5"));
                        urgentHits.add(ing.getName());
                    } else {
                        weightedHits = weightedHits.add(BigDecimal.ONE);
                    }
                } else {
                    missing.add(ing.getName());
                }
            }

            BigDecimal mainCount = BigDecimal.valueOf(mainIngs.size());
            BigDecimal score = weightedHits.divide(mainCount, 2, RoundingMode.HALF_UP);
            BigDecimal hitRate = BigDecimal.valueOf(hitCount).divide(mainCount, 2, RoundingMode.HALF_UP);

            int selectedHits = 0;
            if (hasSelectedIds) {
                for (FoodSnapshot sel : distinctSelected) {
                    boolean matchedByRecipe = allIngs.stream().anyMatch(ing -> matchesIngredient(ing, sel));
                    if (matchedByRecipe) {
                        selectedHits++;
                    }
                }
            }
            evaluated.add(new ScoredMatch(recipe, score, hitRate, hitCount, selectedHits,
                    urgentHits, missing));
        }

        List<ScoredMatch> chosen;
        String matchMode;
        Comparator<ScoredMatch> scoreOrder = Comparator
                .comparing(ScoredMatch::score, Comparator.reverseOrder())
                .thenComparingInt(m -> m.missing().size())
                .thenComparing(m -> m.recipe().getRecipeId());

        if (hasSelectedIds) {
            int requiredSelected = distinctSelected.size();
            List<ScoredMatch> allMatches = evaluated.stream()
                    .filter(m -> m.selectedHits() == requiredSelected)
                    .sorted(scoreOrder)
                    .toList();
            if (!allMatches.isEmpty()) {
                matchMode = "ALL";
                chosen = allMatches;
            } else {
                matchMode = "PARTIAL";
                chosen = evaluated.stream()
                        .filter(m -> m.selectedHits() > 0)
                        .sorted(Comparator.comparingInt(ScoredMatch::selectedHits).reversed().thenComparing(scoreOrder))
                        .toList();
            }
        } else {
            List<ScoredMatch> strict = evaluated.stream()
                    .filter(m -> m.hitCount() > 0 && m.missing().isEmpty())
                    .sorted(scoreOrder)
                    .toList();
            if (!strict.isEmpty()) {
                matchMode = "ALL";
                chosen = strict;
            } else {
                matchMode = "PARTIAL";
                chosen = evaluated.stream()
                        .filter(m -> m.hitCount() > 0 && m.missing().size() <= 2)
                        .sorted(scoreOrder)
                        .toList();
            }
        }

        return chosen.stream().map(m -> toMatchView(m, matchMode)).toList();
    }

    @Override
    public IngredientPlan ingredients(Long userId, RecipePlanCommand cmd) {
        Recipe recipe = requirePublished(cmd.getRecipeId());
        int targetServings = resolveServings(cmd.getServings(), userId, recipe.getServings());
        List<IngredientPlan.Item> items = listIngredients(recipe.getRecipeId()).stream()
                .map(i -> new IngredientPlan.Item(
                        i.getDictId(),
                        i.getName(),
                        scaleQuantity(i.getQuantity(), recipe.getServings(), targetServings),
                        i.getUnit(),
                        Boolean.TRUE.equals(i.getMainIngredient())))
                .toList();
        return new IngredientPlan(recipe.getRecipeId(), recipe.getTitle(), recipe.getServings(), targetServings, items);
    }

    @Override
    public DeductionPlan previewDeduction(Actor actor, RecipePlanCommand cmd) {
        IngredientPlan plan = ingredients(actor.userId(), cmd);
        List<FoodSnapshot> validStock = loadValidStock(actor.userId()).stream()
                .sorted(Comparator.comparing(FoodSnapshot::expireDate).thenComparing(FoodSnapshot::foodId))
                .toList();

        Map<Long, BigDecimal> remainingByFood = new HashMap<>();
        for (FoodSnapshot snap : validStock) {
            remainingByFood.put(snap.foodId(), snap.quantity());
        }

        List<DeductionPlan.Line> lines = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        for (IngredientPlan.Item item : plan.items()) {
            if (item.quantity() == null || item.unit() == null) {
                skipped.add(item.name());
                continue;
            }
            List<FoodSnapshot> matched = validStock.stream()
                    .filter(snap -> matchesIngredient(item.dictId(), item.name(), snap))
                    .filter(snap -> remainingByFood.getOrDefault(snap.foodId(), BigDecimal.ZERO)
                            .compareTo(BigDecimal.ZERO) > 0)
                    .toList();
            if (matched.isEmpty()) {
                skipped.add(item.name());
                continue;
            }

            List<FoodSnapshot> convertible = matched.stream()
                    .filter(snap -> isConvertible(item.unit(), snap.unit()))
                    .toList();

            if (!convertible.isEmpty()) {
                BigDecimal remainingNeed = item.quantity();
                for (FoodSnapshot snap : convertible) {
                    if (remainingNeed.compareTo(BigDecimal.ZERO) <= 0) {
                        break;
                    }
                    BigDecimal avail = remainingByFood.get(snap.foodId());
                    if (avail == null || avail.compareTo(BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                    BigDecimal needInSnapUnit = convert(remainingNeed, item.unit(), snap.unit());
                    if (needInSnapUnit.compareTo(BigDecimal.ZERO) <= 0) {
                        break;
                    }
                    BigDecimal deduct = avail.min(needInSnapUnit).setScale(2, RoundingMode.HALF_UP);
                    lines.add(DeductionPlan.Line.forPreview(
                            item.name(),
                            needInSnapUnit,
                            snap.unit(),
                            snap.foodId(),
                            snap.name(),
                            snap.expireDate(),
                            avail,
                            deduct,
                            false));
                    remainingByFood.put(snap.foodId(), avail.subtract(deduct).setScale(2, RoundingMode.HALF_UP));
                    BigDecimal deductedInItemUnit = convert(deduct, snap.unit(), item.unit());
                    remainingNeed = remainingNeed.subtract(deductedInItemUnit);
                }
            } else {
                FoodSnapshot first = matched.get(0);
                BigDecimal avail = remainingByFood.get(first.foodId());
                lines.add(DeductionPlan.Line.forPreview(
                        item.name(),
                        item.quantity(),
                        item.unit(),
                        first.foodId(),
                        first.name(),
                        first.expireDate(),
                        avail,
                        null,
                        true));
            }
        }

        DeductionPlan result = new DeductionPlan();
        result.setOperationId("rcp-" + UUID.randomUUID().toString().replace("-", ""));
        result.setLines(lines);
        result.setSkipped(skipped);
        return result;
    }

    @Override
    public List<FlowView> consumeRecipe(Actor actor, RecipeConsumeCommand cmd) {
        requirePublished(cmd.getRecipeId());
        DeductionPlan plan = new DeductionPlan();
        plan.setOperationId(cmd.getOperationId().trim());
        plan.setLines(cmd.getLines().stream()
                .map(l -> DeductionPlan.Line.forConsume(l.getFoodId(), l.getQuantity(), l.getUnit()))
                .toList());
        return inventoryService.consumePlan(actor, plan);
    }

    @Override
    public Long submit(Actor actor, RecipeDraftCommand cmd) {
        throw new NotImplementedYetException("RecipeService.submit");
    }

    @Override
    public RecipeView audit(Actor admin, AuditRecipeCommand cmd) {
        throw new NotImplementedYetException("RecipeService.audit");
    }

    @Override
    @Transactional
    public RecipeView saveOfficial(Actor admin, OfficialRecipeCommand cmd) {
        validateOfficialCommand(cmd);
        boolean create = cmd.getRecipeId() == null;
        Recipe row;
        Map<String, Object> before = null;
        if (create) {
            row = new Recipe();
            row.setAuthorId(admin.userId());
            row.setSource(RecipeSource.OFFICIAL);
            row.setAuditStatus(Boolean.TRUE.equals(cmd.getPublish()) ? AuditStatus.PUBLISHED : AuditStatus.DRAFT);
            row.setIsFeatured(false);
            row.setVersion(0);
            applyOfficialFields(row, cmd);
            recipeMapper.insert(row);
        } else {
            if (cmd.getVersion() == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "修改官方菜谱须携带版本号");
            }
            row = recipeMapper.selectById(cmd.getRecipeId());
            if (row == null) {
                throw new BizException(ErrorCode.NOT_FOUND);
            }
            if (row.getSource() != RecipeSource.OFFICIAL) {
                throw new BizException(ErrorCode.FORBIDDEN, "只能修改官方菜谱");
            }
            before = Map.of("title", row.getTitle(), "auditStatus", row.getAuditStatus(), "version", row.getVersion());
            row.setVersion(cmd.getVersion());
            applyOfficialFields(row, cmd);
            if (cmd.getPublish() != null) {
                row.setAuditStatus(cmd.getPublish() ? AuditStatus.PUBLISHED : AuditStatus.DRAFT);
            }
            if (recipeMapper.updateById(row) == 0) {
                throw new BizException(ErrorCode.RECIPE_VERSION_CONFLICT);
            }
            ingredientMapper.delete(new LambdaQueryWrapper<RecipeIngredient>()
                    .eq(RecipeIngredient::getRecipeId, row.getRecipeId()));
        }
        insertIngredients(row.getRecipeId(), cmd.getIngredients());
        auditWriter.appendAudit(new AuditCommand(
                admin.userId(),
                create ? "RECIPE_CREATE" : "RECIPE_UPDATE",
                "recipe:" + row.getRecipeId(),
                before,
                Map.of("title", row.getTitle(), "auditStatus", row.getAuditStatus(), "version", row.getVersion()),
                true));
        RecipeView view = new RecipeView();
        view.setRecipeId(row.getRecipeId());
        view.setAuditStatus(row.getAuditStatus());
        view.setVersion(row.getVersion());
        return view;
    }

    @Override
    @Transactional
    public RecipeView changeStatus(Actor admin, RecipeStatusCommand cmd) {
        if (cmd.getAuditStatus() == null && cmd.getFeatured() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请指定上下架状态或精选开关");
        }
        if (cmd.getAuditStatus() != null
                && cmd.getAuditStatus() != AuditStatus.PUBLISHED
                && cmd.getAuditStatus() != AuditStatus.TAKEN_DOWN) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅支持上架或下架状态");
        }
        if (cmd.getAuditStatus() == AuditStatus.TAKEN_DOWN) {
            String reason = trimToNull(cmd.getReason());
            if (reason == null || reason.length() < 5) {
                throw new BizException(ErrorCode.PARAM_INVALID, "下架原因不少于 5 字");
            }
        }
        Recipe row = recipeMapper.selectById(cmd.getRecipeId());
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        Map<String, Object> before = Map.of(
                "auditStatus", row.getAuditStatus(),
                "featured", Boolean.TRUE.equals(row.getIsFeatured()),
                "version", row.getVersion());
        row.setVersion(cmd.getVersion());
        if (cmd.getAuditStatus() != null) {
            row.setAuditStatus(cmd.getAuditStatus());
            if (cmd.getAuditStatus() == AuditStatus.TAKEN_DOWN) {
                row.setRejectReason(cmd.getReason().trim());
            } else {
                row.setRejectReason(null);
            }
        }
        if (cmd.getFeatured() != null) {
            row.setIsFeatured(cmd.getFeatured());
        }
        if (recipeMapper.updateById(row) == 0) {
            throw new BizException(ErrorCode.RECIPE_VERSION_CONFLICT);
        }
        Map<String, Object> after = Map.of(
                "auditStatus", row.getAuditStatus(),
                "featured", Boolean.TRUE.equals(row.getIsFeatured()),
                "version", row.getVersion());
        auditWriter.appendAudit(new AuditCommand(
                admin.userId(), "RECIPE_STATUS_CHANGE", "recipe:" + row.getRecipeId(), before, after, true));
        RecipeView view = new RecipeView();
        view.setRecipeId(row.getRecipeId());
        view.setAuditStatus(row.getAuditStatus());
        view.setFeatured(Boolean.TRUE.equals(row.getIsFeatured()));
        view.setVersion(row.getVersion());
        return view;
    }

    @Override
    public Page<TipView> tips(TipQuery query) {
        if (query.getTipId() != null) {
            FreshnessTip tip = tipMapper.selectById(query.getTipId());
            if (tip == null || (!query.isAdminView() && !Boolean.TRUE.equals(tip.getPublished()))) {
                throw new BizException(ErrorCode.NOT_FOUND);
            }
            return Page.of(List.of(toTipDetail(tip)), 1);
        }
        String kw = trimToNull(query.getKeyword());
        LambdaQueryWrapper<FreshnessTip> wrapper = new LambdaQueryWrapper<FreshnessTip>()
                .like(kw != null, FreshnessTip::getTitle, kw)
                .eq(!query.isAdminView() || query.getPublished() != null,
                        FreshnessTip::getPublished, query.isAdminView() ? query.getPublished() : Boolean.TRUE)
                .orderByDesc(FreshnessTip::getUpdatedAt, FreshnessTip::getId);
        var page = tipMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(query.getPage(), query.getSize()),
                wrapper);
        List<TipView> list = page.getRecords().stream()
                .map(t -> query.isAdminView() ? toAdminTipCard(t) : toPublicTipCard(t))
                .toList();
        return Page.of(list, page.getTotal());
    }

    @Override
    @Transactional
    public void saveTip(Actor admin, TipCommand cmd) {
        boolean create = cmd.getTipId() == null;
        FreshnessTip row;
        Map<String, Object> before = null;
        if (create) {
            row = new FreshnessTip();
            row.setTitle(cmd.getTitle().trim());
            row.setContent(cmd.getContent().trim());
            row.setDictId(cmd.getDictId());
            row.setPublished(cmd.getPublished() == null ? Boolean.TRUE : cmd.getPublished());
            tipMapper.insert(row);
            cmd.setTipId(row.getId());
        } else {
            row = tipMapper.selectById(cmd.getTipId());
            if (row == null) {
                throw new BizException(ErrorCode.NOT_FOUND);
            }
            before = Map.of("title", row.getTitle(), "published", Boolean.TRUE.equals(row.getPublished()));
            row.setTitle(cmd.getTitle().trim());
            row.setContent(cmd.getContent().trim());
            row.setDictId(cmd.getDictId());
            if (cmd.getPublished() != null) {
                row.setPublished(cmd.getPublished());
            }
            tipMapper.updateById(row);
        }
        auditWriter.appendAudit(new AuditCommand(
                admin.userId(),
                create ? "TIP_CREATE" : "TIP_UPDATE",
                "tip:" + row.getId(),
                before,
                Map.of("title", row.getTitle(), "published", Boolean.TRUE.equals(row.getPublished())),
                true));
    }

    @Override
    @Transactional
    public void deleteTip(Actor admin, Long tipId) {
        FreshnessTip row = tipMapper.selectById(tipId);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        tipMapper.deleteById(tipId);
        auditWriter.appendAudit(new AuditCommand(
                admin.userId(), "TIP_DELETE", "tip:" + tipId, Map.of("title", row.getTitle()), null, true));
    }

    private RecipeView loadPublicDetail(RecipeQuery query) {
        Recipe recipe = requirePublished(query.getRecipeId());
        int targetServings = resolveServings(query.getServings(), query.getViewerUserId(), recipe.getServings());
        List<FoodSnapshot> validStock = query.getViewerUserId() == null
                ? null
                : loadValidStock(query.getViewerUserId());
        List<RecipeView.IngredientView> ingredients = listIngredients(recipe.getRecipeId()).stream()
                .map(i -> new RecipeView.IngredientView(
                        i.getName(),
                        Boolean.TRUE.equals(i.getMainIngredient()),
                        scaleQuantity(i.getQuantity(), recipe.getServings(), targetServings),
                        i.getUnit(),
                        validStock == null ? null : computeStockState(i, validStock)))
                .toList();
        RecipeView view = new RecipeView();
        view.setRecipeId(recipe.getRecipeId());
        view.setTitle(recipe.getTitle());
        view.setTags(recipe.getTags() == null ? List.of() : recipe.getTags());
        view.setCookTimeMinutes(recipe.getCookTimeMinutes());
        view.setServings(recipe.getServings());
        view.setImageUrls(recipe.getImageKeys() == null ? List.of() : recipe.getImageKeys());
        view.setSteps(recipe.getSteps() == null ? List.of() : recipe.getSteps());
        view.setSource(recipe.getSource());
        view.setAuthorNickname(resolveAuthorNickname(recipe));
        view.setIngredients(ingredients);
        view.setFavorited(Boolean.FALSE);
        return view;
    }

    private List<FoodSnapshot> loadValidStock(Long userId) {
        return inventoryService.listAvailable(userId).stream()
                .filter(s -> s.status() == FoodStatus.NORMAL
                        || s.status() == FoodStatus.NEAR
                        || s.status() == FoodStatus.URGENT)
                .filter(s -> s.quantity() != null && s.quantity().compareTo(BigDecimal.ZERO) > 0)
                .toList();
    }

    private static String computeStockState(RecipeIngredient ing, List<FoodSnapshot> validStock) {
        List<FoodSnapshot> matched = findMatchingSnapshots(ing, validStock);
        if (matched.isEmpty()) {
            return "MISSING";
        }
        return matched.stream().anyMatch(RecipeServiceImpl::isUrgentOrNear) ? "HAVE_URGENT" : "HAVE";
    }

    private static List<FoodSnapshot> findMatchingSnapshots(RecipeIngredient ing, List<FoodSnapshot> validStock) {
        return validStock.stream()
                .filter(snap -> matchesIngredient(ing, snap))
                .toList();
    }

    private static boolean matchesIngredient(RecipeIngredient ing, FoodSnapshot snap) {
        return matchesIngredient(ing.getDictId(), ing.getName(), snap);
    }

    private static boolean matchesIngredient(Long dictId, String ingName, FoodSnapshot snap) {
        if (dictId != null && snap.dictId() != null) {
            return dictId.equals(snap.dictId());
        }
        String n1 = normalizeName(ingName);
        String n2 = normalizeName(snap.name());
        return n1 != null && n1.equals(n2);
    }

    private static boolean isUrgentOrNear(FoodSnapshot snap) {
        return snap.status() == FoodStatus.NEAR || snap.status() == FoodStatus.URGENT;
    }

    private static String stockKey(FoodSnapshot snap) {
        if (snap.dictId() != null) {
            return "d:" + snap.dictId();
        }
        return "n:" + normalizeName(snap.name());
    }

    private static boolean containsAllergy(List<RecipeIngredient> ings, List<String> allergies) {
        if (allergies.isEmpty()) {
            return false;
        }
        for (String allergy : allergies) {
            for (RecipeIngredient ing : ings) {
                String n = normalizeName(ing.getName());
                if (n != null && n.contains(allergy)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static MatchView toMatchView(ScoredMatch m, String matchMode) {
        Recipe r = m.recipe();
        MatchView v = new MatchView();
        v.setRecipeId(r.getRecipeId());
        v.setTitle(r.getTitle());
        v.setCoverUrl(r.getImageKeys() != null && !r.getImageKeys().isEmpty() ? r.getImageKeys().get(0) : null);
        v.setCookTimeMinutes(r.getCookTimeMinutes());
        v.setScore(m.score());
        v.setHitRate(m.hitRate());
        v.setUrgentHits(m.urgentHits());
        v.setMissing(m.missing());
        v.setMatchMode(matchMode);
        return v;
    }

    private static boolean isConvertible(Unit u1, Unit u2) {
        if (u1 == null || u2 == null) {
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

    private static String normalizeName(String s) {
        String trimmed = trimToNull(s);
        return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
    }

    private record ScoredMatch(Recipe recipe, BigDecimal score, BigDecimal hitRate, int hitCount,
                               int selectedHits, List<String> urgentHits, List<String> missing) {
    }

    private Recipe requirePublished(Long recipeId) {
        Recipe recipe = recipeMapper.selectById(recipeId);
        if (recipe == null || recipe.getAuditStatus() != AuditStatus.PUBLISHED) {
            throw new BizException(ErrorCode.RECIPE_NOT_FOUND);
        }
        return recipe;
    }

    private List<RecipeIngredient> listIngredients(Long recipeId) {
        return ingredientMapper.selectList(new LambdaQueryWrapper<RecipeIngredient>()
                .eq(RecipeIngredient::getRecipeId, recipeId)
                .orderByAsc(RecipeIngredient::getId));
    }

    private int resolveServings(Integer requested, Long userId, Integer baseServings) {
        if (requested != null) {
            return requested;
        }
        if (userId != null) {
            return profileService.getOwned(userId).householdSize();
        }
        return baseServings == null ? 2 : baseServings;
    }

    private String resolveAuthorNickname(Recipe recipe) {
        if (recipe.getSource() == RecipeSource.OFFICIAL) {
            return "鲜厨官方";
        }
        return profileService.getOwned(recipe.getAuthorId()).nickname();
    }

    private static BigDecimal scaleQuantity(BigDecimal quantity, Integer baseServings, int targetServings) {
        if (quantity == null) {
            return null;
        }
        int base = (baseServings == null || baseServings <= 0) ? 2 : baseServings;
        return quantity.multiply(BigDecimal.valueOf(targetServings))
                .divide(BigDecimal.valueOf(base), 2, RoundingMode.HALF_UP);
    }

    private static void validateOfficialCommand(OfficialRecipeCommand cmd) {
        if (cmd.getImageKeys() != null && cmd.getImageKeys().size() > 3) {
            throw new BizException(ErrorCode.IMAGE_INVALID, "菜谱配图至多 3 张");
        }
        boolean hasMain = false;
        for (OfficialRecipeCommand.IngredientInput ing : cmd.getIngredients()) {
            if (Boolean.TRUE.equals(ing.getMainIngredient())) {
                hasMain = true;
            }
            if ((ing.getQuantity() == null) != (ing.getUnit() == null)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "配料用量与单位须同时填写或同时留空（适量）");
            }
        }
        if (!hasMain) {
            throw new BizException(ErrorCode.PARAM_INVALID, "菜谱至少包含 1 项主料");
        }
    }

    private static void applyOfficialFields(Recipe row, OfficialRecipeCommand cmd) {
        row.setTitle(cmd.getTitle().trim());
        row.setTags(cmd.getTags() == null ? List.of() : cmd.getTags().stream().map(String::trim).toList());
        row.setServings(cmd.getServings() == null ? 2 : cmd.getServings());
        row.setCookTimeMinutes(cmd.getCookTimeMinutes());
        row.setSteps(cmd.getSteps().stream().map(String::trim).toList());
        row.setImageKeys(cmd.getImageKeys() == null ? List.of() : cmd.getImageKeys());
    }

    private void insertIngredients(Long recipeId, List<OfficialRecipeCommand.IngredientInput> inputs) {
        for (OfficialRecipeCommand.IngredientInput in : inputs) {
            RecipeIngredient item = new RecipeIngredient();
            item.setRecipeId(recipeId);
            item.setName(in.getName().trim());
            item.setQuantity(in.getQuantity());
            item.setUnit(in.getUnit());
            item.setMainIngredient(in.getMainIngredient());
            ingredientMapper.insert(item);
        }
    }

    private static RecipeView toPublicCard(Recipe r) {
        RecipeView v = new RecipeView();
        v.setRecipeId(r.getRecipeId());
        v.setTitle(r.getTitle());
        v.setCoverUrl(r.getImageKeys() != null && !r.getImageKeys().isEmpty() ? r.getImageKeys().get(0) : null);
        v.setTags(r.getTags() == null ? List.of() : r.getTags());
        v.setCookTimeMinutes(r.getCookTimeMinutes());
        v.setSource(r.getSource());
        v.setFeatured(Boolean.TRUE.equals(r.getIsFeatured()));
        return v;
    }

    private static RecipeView toAdminCard(Recipe r, List<RecipeIngredient> ingredients) {
        RecipeView v = new RecipeView();
        v.setTags(r.getTags());
        v.setCookTimeMinutes(r.getCookTimeMinutes());
        v.setServings(r.getServings());
        v.setSteps(r.getSteps());
        v.setImageUrls(r.getImageKeys());
        v.setIngredients(ingredients.stream().map(i -> new RecipeView.IngredientView(
                i.getName(), i.getMainIngredient(), i.getQuantity(), i.getUnit(), null)).toList());
        v.setRecipeId(r.getRecipeId());
        v.setTitle(r.getTitle());
        v.setSource(r.getSource());
        v.setAuditStatus(r.getAuditStatus());
        v.setFeatured(Boolean.TRUE.equals(r.getIsFeatured()));
        v.setAuthorId(r.getAuthorId());
        v.setVersion(r.getVersion());
        v.setUpdatedAt(r.getUpdatedAt());
        return v;
    }

    private static TipView toPublicTipCard(FreshnessTip t) {
        TipView v = new TipView();
        v.setTipId(t.getId());
        v.setTitle(t.getTitle());
        String content = t.getContent() == null ? "" : t.getContent();
        v.setSummary(content.length() <= 60 ? content : content.substring(0, 60));
        return v;
    }

    private static TipView toTipDetail(FreshnessTip t) {
        TipView v = new TipView();
        v.setTipId(t.getId());
        v.setTitle(t.getTitle());
        v.setContent(t.getContent());
        v.setUpdatedAt(t.getUpdatedAt());
        return v;
    }

    private static TipView toAdminTipCard(FreshnessTip t) {
        TipView v = toTipDetail(t);
        v.setDictId(t.getDictId());
        v.setPublished(Boolean.TRUE.equals(t.getPublished()));
        return v;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
