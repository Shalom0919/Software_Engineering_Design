package cn.freshchef.shopping.application;

import java.util.List;
import cn.freshchef.aichef.api.AiSelectionCommand;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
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
import org.springframework.stereotype.Service;

/** ShoppingService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class ShoppingServiceImpl implements ShoppingService {

    @Override
    public List<ShoppingView> addFromRecipes(Actor actor, RecipePlanCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.addFromRecipes");
    }

    @Override
    public List<ShoppingView> addFromAi(Actor actor, AiSelectionCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.addFromAi");
    }

    @Override
    public ShoppingView saveManual(Actor actor, ShoppingCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.saveManual");
    }

    @Override
    public List<ShoppingView> list(Actor actor) {
        throw new NotImplementedYetException("ShoppingService.list");
    }

    @Override
    public SyncResult syncChecked(Actor actor, CheckedSyncCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.syncChecked");
    }

    @Override
    public ShoppingView updateItem(Actor actor, ShoppingUpdateCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.updateItem");
    }

    @Override
    public BatchView transfer(Actor actor, ShoppingTransferCommand cmd) {
        throw new NotImplementedYetException("ShoppingService.transfer");
    }

    @Override
    public void onBatchConfirmed(BatchConfirmed event) {
        throw new NotImplementedYetException("ShoppingService.onBatchConfirmed");
    }

    @Override
    public void removeRecipe(Actor actor, Long recipeId) {
        throw new NotImplementedYetException("ShoppingService.removeRecipe");
    }
}
