package cn.freshchef.preentry.application;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.integration.api.BillQuery;
import cn.freshchef.preentry.api.BatchQuery;
import cn.freshchef.preentry.api.BatchSummary;
import cn.freshchef.preentry.api.BatchView;
import cn.freshchef.preentry.api.BillSummary;
import cn.freshchef.preentry.api.ConfirmBatchCommand;
import cn.freshchef.preentry.api.ConfirmationView;
import cn.freshchef.preentry.api.ImportCommand;
import cn.freshchef.preentry.api.NonFoodItemView;
import cn.freshchef.preentry.api.PreEntryService;
import cn.freshchef.preentry.api.ReceiptCommand;
import cn.freshchef.preentry.api.ReviseItemCommand;
import cn.freshchef.preentry.api.ShoppingBatchCommand;
import org.springframework.stereotype.Service;

/** PreEntryService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class PreEntryServiceImpl implements PreEntryService {

    @Override
    public BatchView importBill(Actor actor, ImportCommand cmd) {
        throw new NotImplementedYetException("PreEntryService.importBill");
    }

    @Override
    public BatchView recognizeReceipt(Actor actor, ReceiptCommand cmd) {
        throw new NotImplementedYetException("PreEntryService.recognizeReceipt");
    }

    @Override
    public BatchView fromShopping(ShoppingBatchCommand cmd) {
        throw new NotImplementedYetException("PreEntryService.fromShopping");
    }

    @Override
    public BatchView reviseItem(Actor actor, ReviseItemCommand cmd) {
        throw new NotImplementedYetException("PreEntryService.reviseItem");
    }

    @Override
    public BatchView deleteItem(Actor actor, Long batchId, Long preId, Long revision) {
        throw new NotImplementedYetException("PreEntryService.deleteItem");
    }

    @Override
    public BatchView getBatch(Actor actor, Long batchId) {
        throw new NotImplementedYetException("PreEntryService.getBatch");
    }

    @Override
    public Page<BatchSummary> listBatches(Actor actor, BatchQuery query) {
        throw new NotImplementedYetException("PreEntryService.listBatches");
    }

    @Override
    public List<BillSummary> listBills(Actor actor, BillQuery query) {
        throw new NotImplementedYetException("PreEntryService.listBills");
    }

    @Override
    public Page<NonFoodItemView> listNonFood(Actor actor, YearMonth month, PageQuery page) {
        throw new NotImplementedYetException("PreEntryService.listNonFood");
    }

    @Override
    public ConfirmationView confirm(Actor actor, ConfirmBatchCommand cmd) {
        throw new NotImplementedYetException("PreEntryService.confirm");
    }

    @Override
    public void archive(LocalDate today) {
        throw new NotImplementedYetException("PreEntryService.archive");
    }
}
