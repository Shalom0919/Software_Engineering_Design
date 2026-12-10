package cn.freshchef.recipe.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.AuditCommand;
import cn.freshchef.common.api.AuditWriter;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.AuditStatus;
import cn.freshchef.common.domain.RecipeSource;
import cn.freshchef.inventory.api.DeductionPlan;
import cn.freshchef.inventory.api.FlowView;
import cn.freshchef.profile.api.ProfileService;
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
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 菜谱与保鲜常识服务（详细设计 4.3.1）。 */
@Service
public class RecipeServiceImpl implements RecipeService {

    private final RecipeMapper recipeMapper;
    private final RecipeIngredientMapper ingredientMapper;
    private final FreshnessTipMapper tipMapper;
    private final ProfileService profileService;
    private final AuditWriter auditWriter;

    public RecipeServiceImpl(RecipeMapper recipeMapper, RecipeIngredientMapper ingredientMapper,
                             FreshnessTipMapper tipMapper, ProfileService profileService,
                             AuditWriter auditWriter) {
        this.recipeMapper = recipeMapper;
        this.ingredientMapper = ingredientMapper;
        this.tipMapper = tipMapper;
        this.profileService = profileService;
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
        List<RecipeView> list = page.getRecords().stream()
                .map(r -> query.isAdminView() ? toAdminCard(r) : toPublicCard(r))
                .toList();
        return Page.of(list, page.getTotal());
    }

    @Override
    public List<MatchView> match(Long userId, MatchQuery query) {
        throw new NotImplementedYetException("RecipeService.match");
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
        throw new NotImplementedYetException("RecipeService.previewDeduction");
    }

    @Override
    public List<FlowView> consumeRecipe(Actor actor, RecipeConsumeCommand cmd) {
        throw new NotImplementedYetException("RecipeService.consumeRecipe");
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
                .eq(query.isAdminView() ? query.getPublished() != null : true,
                        FreshnessTip::getPublished, query.isAdminView() ? query.getPublished() : true)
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
        List<RecipeView.IngredientView> ingredients = listIngredients(recipe.getRecipeId()).stream()
                .map(i -> new RecipeView.IngredientView(
                        i.getName(),
                        Boolean.TRUE.equals(i.getMainIngredient()),
                        scaleQuantity(i.getQuantity(), recipe.getServings(), targetServings),
                        i.getUnit(),
                        null))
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

    private static RecipeView toAdminCard(Recipe r) {
        RecipeView v = new RecipeView();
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
        TipView v = new TipView();
        v.setTipId(t.getId());
        v.setTitle(t.getTitle());
        v.setDictId(t.getDictId());
        v.setPublished(Boolean.TRUE.equals(t.getPublished()));
        v.setUpdatedAt(t.getUpdatedAt());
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
