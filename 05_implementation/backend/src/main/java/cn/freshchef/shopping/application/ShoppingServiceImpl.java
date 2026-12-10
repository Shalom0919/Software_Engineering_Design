package cn.freshchef.shopping.application;

import cn.freshchef.aichef.api.AiSelectionCommand;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.ShoppingSource;
import cn.freshchef.common.domain.ShoppingStatus;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.common.event.BatchConfirmed;
import cn.freshchef.preentry.api.BatchView;
import cn.freshchef.recipe.api.RecipePlanCommand;
import cn.freshchef.shopping.api.CheckedSyncCommand;
import cn.freshchef.shopping.api.ShoppingCommand;
import cn.freshchef.shopping.api.ShoppingService;
import cn.freshchef.shopping.api.ShoppingTransferCommand;
import cn.freshchef.shopping.api.ShoppingUpdateCommand;
import cn.freshchef.shopping.api.ShoppingView;
import cn.freshchef.shopping.api.SyncResult;
import cn.freshchef.shopping.domain.ShoppingItem;
import cn.freshchef.shopping.domain.ShoppingItemRecipe;
import cn.freshchef.shopping.infrastructure.ShoppingItemMapper;
import cn.freshchef.shopping.infrastructure.ShoppingItemRecipeMapper;
import cn.freshchef.sysadmin.api.SystemAdminService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 采购清单服务（详细设计 4.3.2、6.9）。 */
@Service
public class ShoppingServiceImpl implements ShoppingService {

    private final ShoppingItemMapper itemMapper;
    private final ShoppingItemRecipeMapper recipeMapper;
    private final SystemAdminService sysadminService;

    public ShoppingServiceImpl(ShoppingItemMapper itemMapper, ShoppingItemRecipeMapper recipeMapper,
                               SystemAdminService sysadminService) {
        this.itemMapper = itemMapper;
        this.recipeMapper = recipeMapper;
        this.sysadminService = sysadminService;
    }

    @Override
    public List<ShoppingView> addFromRecipes(Actor actor, RecipePlanCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.addFromRecipes");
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
    public List<ShoppingView> list(Actor actor) {
        throw new NotImplementedYetException("ShoppingService.list");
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
    public BatchView transfer(Actor actor, ShoppingTransferCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.transfer");
    }

    @Override
    @EventListener
    @Transactional
    public void onBatchConfirmed(BatchConfirmed event) {
        if (event == null || event.sourceItemIds() == null || event.sourceItemIds().isEmpty()) {
            return;
        }
        for (Long itemId : event.sourceItemIds()) {
            ShoppingItem item = itemMapper.selectById(itemId);
            if (item == null
                    || !event.userId().equals(item.getUserId())
                    || !event.batchId().equals(item.getPreEntryBatchId())) {
                continue;
            }
            if (item.getBuyStatus() != ShoppingStatus.STOCKED) {
                itemMapper.update(null, new LambdaUpdateWrapper<ShoppingItem>()
                        .eq(ShoppingItem::getItemId, itemId)
                        .set(ShoppingItem::getBuyStatus, ShoppingStatus.STOCKED));
            }
        }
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

    private static ShoppingView manualView(Long itemId, boolean merged, BigDecimal quantity, Unit unit) {
        ShoppingView v = new ShoppingView();
        v.setItemId(itemId);
        v.setMerged(merged);
        v.setQuantity(quantity);
        v.setUnit(unit);
        return v;
    }
}
