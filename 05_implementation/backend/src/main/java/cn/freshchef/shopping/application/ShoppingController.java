package cn.freshchef.shopping.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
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
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * ShoppingController：承接 API-SHOP-01～09（清单与离线同步）。
 * 只做身份提取、参数校验与响应包装，业务在 ShoppingService 中完成（详细设计 5.1、5.2）。
 */
@RestController
@RequireRoles({Role.USER})
public class ShoppingController {

    private final ShoppingService service;

    public ShoppingController(ShoppingService service) {
        this.service = service;
    }

    /** API-SHOP-01 查询采购清单。 */
    @GetMapping("/api/v1/shopping/items")
    public ApiResponse<ShoppingListResult> listItems(@RequestParam(defaultValue = "false") boolean includeStocked) {
        return ApiResponse.ok(service.list(ActorContext.require(), includeStocked));
    }

    /** API-SHOP-02 手动添加清单项。 */
    @PostMapping("/api/v1/shopping/items")
    public ApiResponse<ShoppingView> addManual(@Valid @RequestBody ShoppingCommand cmd) {
        return ApiResponse.ok(service.saveManual(ActorContext.require(), cmd));
    }

    /** API-SHOP-03 按菜谱加入清单（用户 · I1 · UC-07、UC-08）。 */
    @PostMapping("/api/v1/shopping/items/from-recipes")
    public ApiResponse<FromRecipesResult> addFromRecipes(@Valid @RequestBody FromRecipesCommand cmd) {
        return ApiResponse.ok(service.addFromRecipes(ActorContext.require(), cmd));
    }

    /** API-SHOP-04 从 AI 方案导入缺料（Iteration 2，本阶段保持 501 占位）。 */
    @PostMapping("/api/v1/shopping/items/from-ai")
    public ApiResponse<Object> addFromAi() {
        throw new NotImplementedYetException("API-SHOP-04 从 AI 方案导入缺料");
    }

    /** API-SHOP-05 修改清单项。 */
    @PutMapping("/api/v1/shopping/items/{itemId}")
    public ApiResponse<ShoppingView> updateItem(@PathVariable Long itemId,
                                                @Valid @RequestBody ShoppingUpdateCommand cmd) {
        cmd.setItemId(itemId);
        cmd.setRemove(false);
        return ApiResponse.ok(service.updateItem(ActorContext.require(), cmd));
    }

    /** API-SHOP-06 一键转入预录入批次。 */
    @PostMapping("/api/v1/shopping/transfer")
    public ApiResponse<Map<String, Long>> transfer(@Valid @RequestBody ShoppingTransferCommand cmd) {
        return ApiResponse.ok(Map.of("batchId", service.transfer(ActorContext.require(), cmd).getBatchId()));
    }

    /** API-SHOP-07 删除清单项（置 REMOVED 并清理菜谱贡献）。 */
    @DeleteMapping("/api/v1/shopping/items/{itemId}")
    public ApiResponse<Void> deleteItem(@PathVariable Long itemId) {
        ShoppingUpdateCommand cmd = new ShoppingUpdateCommand();
        cmd.setItemId(itemId);
        cmd.setRemove(true);
        service.updateItem(ActorContext.require(), cmd);
        return ApiResponse.ok();
    }

    /** API-SHOP-08 弱网勾选同步。 */
    @PostMapping("/api/v1/shopping/items/sync-checked")
    public ApiResponse<SyncResult> syncChecked(@Valid @RequestBody CheckedSyncCommand cmd) {
        return ApiResponse.ok(service.syncChecked(ActorContext.require(), cmd));
    }

    /** API-SHOP-09 取消计划菜谱。 */
    @DeleteMapping("/api/v1/shopping/recipes/{recipeId}")
    public ApiResponse<Map<String, List<ShoppingView>>> cancelRecipe(@PathVariable Long recipeId) {
        return ApiResponse.ok(Map.of("items", service.removeRecipe(ActorContext.require(), recipeId)));
    }
}
