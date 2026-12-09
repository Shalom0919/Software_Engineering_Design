package cn.freshchef.inventory.application;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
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
import org.springframework.stereotype.Service;

/** InventoryService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class InventoryServiceImpl implements InventoryService {

    @Override
    public FoodView addManual(Actor actor, FoodCommand cmd) {
        throw new NotImplementedYetException("InventoryService.addManual");
    }

    @Override
    public Page<FoodView> list(Actor actor, FoodQuery query) {
        throw new NotImplementedYetException("InventoryService.list");
    }

    @Override
    public InventoryOverview overview(Actor actor) {
        throw new NotImplementedYetException("InventoryService.overview");
    }

    @Override
    public FoodEstimate estimate(Actor actor, EstimateQuery query) {
        throw new NotImplementedYetException("InventoryService.estimate");
    }

    @Override
    public FoodView acceptConfirmed(ConfirmedFood cmd) {
        throw new NotImplementedYetException("InventoryService.acceptConfirmed");
    }

    @Override
    public FlowView consume(Actor actor, ConsumeCommand cmd) {
        throw new NotImplementedYetException("InventoryService.consume");
    }

    @Override
    public FlowView discard(Actor actor, DiscardCommand cmd) {
        throw new NotImplementedYetException("InventoryService.discard");
    }

    @Override
    public FlowView updateLevel(Actor actor, LevelCommand cmd) {
        throw new NotImplementedYetException("InventoryService.updateLevel");
    }

    @Override
    public FoodView revoke(Actor actor, Long logId) {
        throw new NotImplementedYetException("InventoryService.revoke");
    }

    @Override
    public List<FlowView> consumePlan(Actor actor, DeductionPlan plan) {
        throw new NotImplementedYetException("InventoryService.consumePlan");
    }

    @Override
    public FoodView update(Actor actor, FoodUpdateCommand cmd) {
        throw new NotImplementedYetException("InventoryService.update");
    }

    @Override
    public BatchProgress transitBatch(LocalDate today, Long cursor, int size) {
        throw new NotImplementedYetException("InventoryService.transitBatch");
    }

    @Override
    public List<FoodSnapshot> listAvailable(Long userId) {
        throw new NotImplementedYetException("InventoryService.listAvailable");
    }

    @Override
    public FlowAggregate aggregateFlows(Long userId, YearMonth month) {
        throw new NotImplementedYetException("InventoryService.aggregateFlows");
    }
}
