package cn.freshchef.inventory.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.FoodStatus;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.inventory.api.ConsumeCommand;
import cn.freshchef.inventory.api.DiscardCommand;
import cn.freshchef.inventory.api.EstimateQuery;
import cn.freshchef.inventory.api.FlowView;
import cn.freshchef.inventory.api.FoodCommand;
import cn.freshchef.inventory.api.FoodEstimate;
import cn.freshchef.inventory.api.FoodQuery;
import cn.freshchef.inventory.api.FoodUpdateCommand;
import cn.freshchef.inventory.api.FoodView;
import cn.freshchef.inventory.api.InventoryOverview;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.inventory.api.LevelCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * InventoryController：承接 API-INV-01～09（库存、核销与撤销）。
 * 只做身份提取、参数校验与响应包装，业务在 InventoryService 中完成（详细设计 5.1、5.2）。
 */
@Validated
@RestController
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    /** API-INV-01 库存列表（用户 · I1 · UC-04、UC-06）。 */
    @GetMapping("/api/v1/inventory/foods")
    @RequireRoles({Role.USER})
    public ApiResponse<Page<FoodView>> listFoods(
            @RequestParam(required = false) StorageZone storageZone,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        FoodQuery query = new FoodQuery();
        query.setStorageZone(storageZone);
        query.setCategory(category);
        query.setStatuses(parseStatuses(status));
        query.setKeyword(keyword);
        query.setPage(page);
        query.setSize(size);
        return ApiResponse.ok(service.list(ActorContext.require(), query));
    }

    /** API-INV-02 库存概览（用户 · I1 · UC-04）。 */
    @GetMapping("/api/v1/inventory/overview")
    @RequireRoles({Role.USER})
    public ApiResponse<InventoryOverview> overview() {
        return ApiResponse.ok(service.overview(ActorContext.require()));
    }

    /** API-INV-03 入库预估（用户 · I1 · UC-04）。 */
    @GetMapping("/api/v1/inventory/foods/estimate")
    @RequireRoles({Role.USER})
    public ApiResponse<FoodEstimate> estimate(
            @RequestParam String name,
            @RequestParam(required = false) StorageZone storageZone,
            @RequestParam(required = false) BigDecimal quantity,
            @RequestParam(required = false) String unit,
            @RequestParam(required = false) LocalDate purchaseDate,
            @RequestParam(required = false) LocalDate expireDate) {
        if (quantity != null && quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "预估数量必须大于 0");
        }
        EstimateQuery query = new EstimateQuery();
        query.setName(name);
        query.setStorageZone(storageZone);
        query.setQuantity(quantity);
        query.setUnit(parseUnit(unit));
        query.setPurchaseDate(purchaseDate);
        query.setExpireDate(expireDate);
        return ApiResponse.ok(service.estimate(ActorContext.require(), query));
    }

    /** API-INV-04 手动入库（用户 · I1 · UC-04）。 */
    @PostMapping("/api/v1/inventory/foods")
    @RequireRoles({Role.USER})
    public ApiResponse<FoodView> addFood(@Valid @RequestBody FoodCommand cmd) {
        return ApiResponse.ok(service.addManual(ActorContext.require(), cmd));
    }

    /** API-INV-05 修改食材信息（用户 · I1 · UC-04）。 */
    @PutMapping("/api/v1/inventory/foods/{foodId}")
    @RequireRoles({Role.USER})
    public ApiResponse<FoodView> updateFood(@PathVariable Long foodId,
                                            @Valid @RequestBody FoodUpdateCommand cmd) {
        cmd.setFoodId(foodId);
        return ApiResponse.ok(service.update(ActorContext.require(), cmd));
    }

    /** API-INV-06 消耗扣减（用户 · I1 · UC-04）。 */
    @PostMapping("/api/v1/inventory/foods/{foodId}/consume")
    @RequireRoles({Role.USER})
    public ApiResponse<FlowView> consume(@PathVariable Long foodId,
                                         @Valid @RequestBody ConsumeCommand cmd) {
        cmd.setFoodId(foodId);
        return ApiResponse.ok(service.consume(ActorContext.require(), cmd));
    }

    /** API-INV-07 过期丢弃（用户 · I1 · UC-04、UC-10）。 */
    @PostMapping("/api/v1/inventory/foods/{foodId}/discard")
    @RequireRoles({Role.USER})
    public ApiResponse<FlowView> discard(@PathVariable Long foodId,
                                         @Valid @RequestBody DiscardCommand cmd) {
        cmd.setFoodId(foodId);
        return ApiResponse.ok(service.discard(ActorContext.require(), cmd));
    }

    /** API-INV-08 更新调料余量（用户 · I1 · UC-04）。 */
    @PutMapping("/api/v1/inventory/foods/{foodId}/remaining-level")
    @RequireRoles({Role.USER})
    public ApiResponse<FlowView> updateRemainingLevel(@PathVariable Long foodId,
                                                      @Valid @RequestBody LevelCommand cmd) {
        cmd.setFoodId(foodId);
        return ApiResponse.ok(service.updateLevel(ActorContext.require(), cmd));
    }

    /** API-INV-09 撤销最近一次核销（用户 · I1 · UC-04）。 */
    @PostMapping("/api/v1/inventory/logs/{logId}/revoke")
    @RequireRoles({Role.USER})
    public ApiResponse<FoodView> revokeLog(@PathVariable Long logId) {
        return ApiResponse.ok(service.revoke(ActorContext.require(), logId));
    }

    private static List<FoodStatus> parseStatuses(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return Arrays.stream(status.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(FoodStatus::valueOf)
                    .toList();
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "非法状态参数：" + status);
        }
    }

    private static Unit parseUnit(String unit) {
        if (unit == null || unit.isBlank()) {
            return null;
        }
        try {
            return Unit.fromCode(unit.trim());
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, e.getMessage());
        }
    }
}
