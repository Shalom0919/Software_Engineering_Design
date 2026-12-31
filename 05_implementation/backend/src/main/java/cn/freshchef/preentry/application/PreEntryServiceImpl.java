package cn.freshchef.preentry.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.DomainEventPublisher;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.FileStore;
import cn.freshchef.common.api.JobCommand;
import cn.freshchef.common.api.JobLease;
import cn.freshchef.common.api.JobRunService;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.JobStatus;
import cn.freshchef.common.domain.PreEntrySource;
import cn.freshchef.common.domain.PreEntryStatus;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.common.event.BatchConfirmed;
import cn.freshchef.inventory.api.ConfirmedFood;
import cn.freshchef.inventory.api.FoodView;
import cn.freshchef.inventory.api.InventoryService;
import cn.freshchef.integration.api.BillGateway;
import cn.freshchef.integration.api.BillPayload;
import cn.freshchef.integration.api.BillQuery;
import cn.freshchef.ledger.api.ExpenseCommand;
import cn.freshchef.ledger.api.LedgerService;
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
import cn.freshchef.preentry.domain.PreEntryBatch;
import cn.freshchef.preentry.domain.PreEntryItem;
import cn.freshchef.preentry.infrastructure.PreEntryBatchMapper;
import cn.freshchef.preentry.infrastructure.PreEntryItemMapper;
import cn.freshchef.sysadmin.api.DictionaryView;
import cn.freshchef.sysadmin.api.SystemAdminService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** 预录入与双轨确认服务（详细设计 4.2.2、6.2）。外部取数在事务外，确认在单事务内完成。 */
@Service
public class PreEntryServiceImpl implements PreEntryService {

    private static final String JOB_J4 = "J4";
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal MAX_ITEM_VALUE = new BigDecimal("99999");
    private static final BigDecimal WARN_RATIO = new BigDecimal("0.05");

    private final PreEntryBatchMapper batchMapper;
    private final PreEntryItemMapper itemMapper;
    private final BillGateway billGateway;
    private final SystemAdminService sysadminService;
    private final InventoryService inventoryService;
    private final LedgerService ledgerService;
    private final DomainEventPublisher eventPublisher;
    private final FileStore fileStore;
    private final ConfigReader configReader;
    private final JobRunService jobRunService;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public PreEntryServiceImpl(PreEntryBatchMapper batchMapper, PreEntryItemMapper itemMapper,
                               BillGateway billGateway, SystemAdminService sysadminService,
                               InventoryService inventoryService, LedgerService ledgerService,
                               DomainEventPublisher eventPublisher, FileStore fileStore,
                               ConfigReader configReader,
                               JobRunService jobRunService, Clock clock,
                               PlatformTransactionManager transactionManager) {
        this.batchMapper = batchMapper;
        this.itemMapper = itemMapper;
        this.billGateway = billGateway;
        this.sysadminService = sysadminService;
        this.inventoryService = inventoryService;
        this.ledgerService = ledgerService;
        this.eventPublisher = eventPublisher;
        this.fileStore = fileStore;
        this.configReader = configReader;
        this.jobRunService = jobRunService;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public BatchView importBill(Actor actor, ImportCommand cmd) {
        if (actor == null || cmd == null || cmd.getSource() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "导入来源不能为空");
        }
        if (cmd.getSource() == PreEntrySource.RECEIPT || cmd.getSource() == PreEntrySource.SHOPPING_LIST) {
            throw new BizException(ErrorCode.PARAM_INVALID, "该来源不能通过本接口创建");
        }
        String sourceRef = cmd.getSource() == PreEntrySource.BARCODE ? cmd.getBarcode() : cmd.getBillRef();
        if (sourceRef == null || sourceRef.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    cmd.getSource() == PreEntrySource.BARCODE ? "条码不能为空" : "账单编号不能为空");
        }
        PreEntryBatch existing = findBySource(actor.userId(), cmd.getSource(), sourceRef);
        if (existing != null) {
            return toView(existing);
        }

        BillQuery query = new BillQuery();
        query.setSource(cmd.getSource());
        query.setBarcode(cmd.getBarcode());
        query.setBillRef(cmd.getBillRef());
        BillPayload payload = billGateway.fetchBill(query);
        if (payload == null) {
            throw new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE);
        }

        LocalDate today = LocalDate.now(clock);
        LocalDate purchaseDate = cmd.getSource() == PreEntrySource.BARCODE ? today : payload.getPurchaseDate();
        if (purchaseDate != null && purchaseDate.isAfter(today)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "购买日期不能晚于今天");
        }
        List<PreEntryItem> items = new ArrayList<>();
        int filtered = 0;
        if (cmd.getSource() == PreEntrySource.BARCODE) {
            PreEntryItem item = fromBarcode(payload, today);
            if (item == null) {
                throw new BizException(ErrorCode.BARCODE_NOT_FOUND);
            }
            items.add(item);
        } else {
            if (payload.getItems() != null) {
                for (BillPayload.Item row : payload.getItems()) {
                    PreEntryItem item = fromBillRow(row, purchaseDate);
                    if (item == null) {
                        filtered++;
                    } else {
                        items.add(item);
                    }
                }
            }
        }

        BigDecimal itemsAmount = itemsAmount(items);
        boolean warning = totalWarning(payload.getTotalAmount(), itemsAmount);
        int filteredCount = filtered;
        try {
            return transactionTemplate.execute(status -> {
                PreEntryBatch batch = new PreEntryBatch();
                LocalDateTime now = LocalDateTime.now(clock);
                batch.setUserId(actor.userId());
                batch.setSource(cmd.getSource());
                batch.setPurchaseDate(purchaseDate);
                batch.setSourceRef(sourceRef);
                batch.setTotalAmount(scale(payload.getTotalAmount()));
                batch.setFilteredCount(filteredCount);
                batch.setTotalWarning(warning);
                batch.setTotalReviewed(false);
                batch.setCreatedAt(now);
                batch.setUpdatedAt(now);
                batchMapper.insert(batch);
                for (PreEntryItem item : items) {
                    item.setUserId(actor.userId());
                    item.setBatchId(batch.getId());
                    item.setCreatedAt(now);
                    item.setUpdatedAt(now);
                    itemMapper.insert(item);
                }
                return toView(batch, items);
            });
        } catch (DuplicateKeyException e) {
            PreEntryBatch duplicate = findBySource(actor.userId(), cmd.getSource(), sourceRef);
            if (duplicate != null) {
                return toView(duplicate);
            }
            throw e;
        }
    }

    @Override
    public BatchView recognizeReceipt(Actor actor, ReceiptCommand cmd) {
        throw new NotImplementedYetException("PreEntryService.recognizeReceipt");
    }

    @Override
    @Transactional
    public BatchView fromShopping(ShoppingBatchCommand cmd) {
        if (cmd == null || cmd.getUserId() == null || cmd.getItems() == null || cmd.getItems().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "转入清单项不能为空");
        }
        String sourceRef = shoppingSourceRef(cmd.getItems());
        PreEntryBatch existing = findBySource(cmd.getUserId(), PreEntrySource.SHOPPING_LIST, sourceRef);
        if (existing != null) {
            return toView(existing);
        }

        LocalDate today = LocalDate.now(clock);
        List<PreEntryItem> items = new ArrayList<>();
        for (ShoppingBatchCommand.ItemSnapshot snapshot : cmd.getItems()) {
            PreEntryItem item = new PreEntryItem();
            Optional<DictionaryView> dict = sysadminService.match(snapshot.getIngredientName());
            item.setRawName(snapshot.getIngredientName());
            item.setDictId(dict.map(DictionaryView::dictId).orElse(null));
            item.setItemType(dict.map(DictionaryView::itemType).orElse(ItemType.FOOD));
            item.setCategory(dict.map(DictionaryView::category).orElse(Category.OTHER_FOOD));
            item.setQuantity(snapshot.getQuantity() == null ? BigDecimal.ONE : scale(snapshot.getQuantity()));
            item.setUnit(snapshot.getUnit() != null ? snapshot.getUnit()
                    : dict.map(DictionaryView::baseUnit).orElse(Unit.PIECE));
            item.setPrice(ZERO);
            item.setShoppingItemId(snapshot.getItemId());
            applyFoodDefaults(item, dict, today);
            item.setProcessStatus(reviewNeeded(item, dict) ? PreEntryStatus.REVIEW : PreEntryStatus.PENDING);
            items.add(item);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        PreEntryBatch batch = new PreEntryBatch();
        batch.setUserId(cmd.getUserId());
        batch.setSource(PreEntrySource.SHOPPING_LIST);
        batch.setPurchaseDate(today);
        batch.setSourceRef(sourceRef);
        batch.setTotalAmount(null);
        batch.setFilteredCount(0);
        batch.setTotalWarning(false);
        batch.setTotalReviewed(false);
        batch.setCreatedAt(now);
        batch.setUpdatedAt(now);
        try {
            batchMapper.insert(batch);
        } catch (DuplicateKeyException e) {
            PreEntryBatch duplicate = findBySource(cmd.getUserId(), PreEntrySource.SHOPPING_LIST, sourceRef);
            if (duplicate != null) {
                return toView(duplicate);
            }
            throw e;
        }
        for (PreEntryItem item : items) {
            item.setUserId(cmd.getUserId());
            item.setBatchId(batch.getId());
            item.setCreatedAt(now);
            item.setUpdatedAt(now);
            itemMapper.insert(item);
        }
        return toView(batch, items);
    }

    @Override
    @Transactional
    public BatchView reviseItem(Actor actor, ReviseItemCommand cmd) {
        if (cmd == null || cmd.getBatchId() == null || cmd.getPreId() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "批次与条目编号不能为空");
        }
        PreEntryBatch batch = requireEditableBatch(actor, cmd.getBatchId());
        PreEntryItem item = requireItem(actor, batch.getId(), cmd.getPreId());

        if (cmd.getRawName() != null) {
            item.setRawName(cmd.getRawName().trim());
        }
        if (cmd.getCategory() != null) {
            item.setCategory(cmd.getCategory());
        }
        if (cmd.getItemType() != null) {
            item.setItemType(cmd.getItemType());
            if (cmd.getItemType() == ItemType.NON_FOOD) {
                item.setStorageZone(null);
                item.setExpireDate(null);
            }
        }
        if (cmd.getQuantity() != null) {
            if (cmd.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.PARAM_INVALID, "数量必须大于 0");
            }
            item.setQuantity(scale(cmd.getQuantity()));
        }
        if (cmd.getUnit() != null) {
            item.setUnit(cmd.getUnit());
        }
        if (cmd.getPrice() != null) {
            if (cmd.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new BizException(ErrorCode.PARAM_INVALID, "金额不能为负");
            }
            item.setPrice(scale(cmd.getPrice()));
        }
        if (cmd.getStorageZone() != null) {
            item.setStorageZone(cmd.getStorageZone());
        }
        if (cmd.getExpireDate() != null) {
            item.setExpireDate(cmd.getExpireDate());
        }
        if (Boolean.TRUE.equals(cmd.getReviewed()) && item.getProcessStatus() == PreEntryStatus.REVIEW) {
            item.setProcessStatus(PreEntryStatus.PENDING);
        }
        item.setUpdatedAt(LocalDateTime.now(clock));
        itemMapper.updateById(item);

        List<PreEntryItem> items = listItems(batch.getId());
        LocalDate purchaseDate = cmd.getPurchaseDate();
        if (purchaseDate != null && !purchaseDate.equals(batch.getPurchaseDate())) {
            if (batch.getPurchaseDate() != null || purchaseDate.isAfter(LocalDate.now(clock))) {
                throw new BizException(ErrorCode.PARAM_INVALID, "仅可补填缺失的购买日，且不得晚于今天");
            }
            batch.setPurchaseDate(purchaseDate);
            // 同张单据只补一次日期，保留已经人工指定的过期日。
            for (PreEntryItem row : items) {
                if (row.getItemType() == ItemType.FOOD && row.getExpireDate() == null) {
                    applyFoodDefaults(row, sysadminService.match(row.getRawName()), purchaseDate);
                    itemMapper.updateById(row);
                }
            }
        }
        saveBatchReview(batch, items);
        return toView(batch, items);
    }

    @Override
    @Transactional
    public BatchView deleteItem(Actor actor, Long batchId, Long preId) {
        PreEntryBatch batch = requireEditableBatch(actor, batchId);
        PreEntryItem item = requireItem(actor, batchId, preId);
        itemMapper.update(null, new LambdaUpdateWrapper<PreEntryItem>()
                .eq(PreEntryItem::getPreId, item.getPreId())
                .set(PreEntryItem::getProcessStatus, PreEntryStatus.DELETED)
                .set(PreEntryItem::getUpdatedAt, LocalDateTime.now(clock)));
        List<PreEntryItem> items = listItems(batchId);
        saveBatchReview(batch, items);
        return toView(batch, items);
    }

    @Override
    public BatchView getBatch(Actor actor, Long batchId) {
        PreEntryBatch batch = batchMapper.selectById(batchId);
        if (batch == null || !batch.getUserId().equals(actor.userId())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return toView(batch);
    }

    @Override
    public Page<BatchSummary> listBatches(Actor actor, BatchQuery query) {
        BatchQuery q = query == null ? new BatchQuery() : query;
        boolean confirmed = Boolean.TRUE.equals(q.getConfirmed());
        LambdaQueryWrapper<PreEntryBatch> wrapper = new LambdaQueryWrapper<PreEntryBatch>()
                .eq(PreEntryBatch::getUserId, actor.userId())
                .isNotNull(confirmed, PreEntryBatch::getConfirmedAt)
                .isNull(!confirmed, PreEntryBatch::getConfirmedAt)
                .orderByDesc(PreEntryBatch::getId);
        var page = batchMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(q.getPage(), q.getSize()),
                wrapper);
        List<Long> batchIds = page.getRecords().stream().map(PreEntryBatch::getId).toList();
        Map<Long, int[]> counts = new HashMap<>();
        if (!batchIds.isEmpty()) {
            List<PreEntryItem> items = itemMapper.selectList(new LambdaQueryWrapper<PreEntryItem>()
                    .in(PreEntryItem::getBatchId, batchIds)
                    .ne(PreEntryItem::getProcessStatus, PreEntryStatus.DELETED));
            for (PreEntryItem item : items) {
                int[] count = counts.computeIfAbsent(item.getBatchId(), id -> new int[2]);
                count[0]++;
                if (item.getProcessStatus() == PreEntryStatus.REVIEW) {
                    count[1]++;
                }
            }
        }
        List<BatchSummary> list = page.getRecords().stream().map(batch -> {
            int[] count = counts.getOrDefault(batch.getId(), new int[2]);
            BatchSummary summary = new BatchSummary();
            summary.setBatchId(batch.getId());
            summary.setSource(batch.getSource());
            summary.setItemCount(count[0]);
            summary.setReviewCount(count[1]);
            summary.setTotalWarning(Boolean.TRUE.equals(batch.getTotalWarning()));
            summary.setCreatedAt(batch.getCreatedAt());
            summary.setConfirmedAt(batch.getConfirmedAt());
            return summary;
        }).toList();
        return Page.of(list, page.getTotal());
    }

    @Override
    public List<BillSummary> listBills(Actor actor, BillQuery query) {
        if (query == null || query.getSource() == null
                || query.getSource() == PreEntrySource.BARCODE
                || query.getSource() == PreEntrySource.RECEIPT
                || query.getSource() == PreEntrySource.SHOPPING_LIST) {
            throw new BizException(ErrorCode.PARAM_INVALID, "账单来源只能是支付账单或生鲜订单");
        }
        BillQuery gatewayQuery = new BillQuery();
        gatewayQuery.setSource(query.getSource());
        gatewayQuery.setPayerRef(payerRef(actor.userId()));
        gatewayQuery.setDays(query.getDays() == null ? 7 : query.getDays());
        BillPayload payload = billGateway.fetchBill(gatewayQuery);
        if (payload == null || payload.getBills() == null) {
            throw new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE);
        }
        List<String> refs = payload.getBills().stream().map(BillPayload.Bill::getBillRef).toList();
        Set<String> imported = refs.isEmpty() ? Set.of() : batchMapper.selectList(
                        new LambdaQueryWrapper<PreEntryBatch>()
                                .eq(PreEntryBatch::getUserId, actor.userId())
                                .eq(PreEntryBatch::getSource, query.getSource())
                                .in(PreEntryBatch::getSourceRef, refs))
                .stream().map(PreEntryBatch::getSourceRef).collect(Collectors.toSet());
        return payload.getBills().stream().map(bill -> {
            BillSummary summary = new BillSummary();
            summary.setBillRef(bill.getBillRef());
            summary.setMerchant(bill.getMerchant());
            summary.setPaidAt(bill.getPaidAt());
            summary.setTotalAmount(scale(bill.getTotalAmount()));
            summary.setItemCount(bill.getItemCount());
            summary.setImported(imported.contains(bill.getBillRef()));
            return summary;
        }).toList();
    }

    @Override
    public Page<NonFoodItemView> listNonFood(Actor actor, YearMonth month, PageQuery page) {
        if (month == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "月份不能为空");
        }
        List<PreEntryBatch> batches = batchMapper.selectList(new LambdaQueryWrapper<PreEntryBatch>()
                .eq(PreEntryBatch::getUserId, actor.userId())
                .isNotNull(PreEntryBatch::getConfirmedAt)
                .between(PreEntryBatch::getPurchaseDate, month.atDay(1), month.atEndOfMonth()));
        if (batches.isEmpty()) {
            return Page.empty();
        }
        Map<Long, LocalDateTime> confirmedAt = batches.stream()
                .collect(Collectors.toMap(PreEntryBatch::getId, PreEntryBatch::getConfirmedAt));
        PageQuery q = page == null ? new PageQuery() : page;
        var itemPage = itemMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(q.getPage(), q.getSize()),
                new LambdaQueryWrapper<PreEntryItem>()
                        .in(PreEntryItem::getBatchId, batches.stream().map(PreEntryBatch::getId).toList())
                        .eq(PreEntryItem::getUserId, actor.userId())
                        .eq(PreEntryItem::getItemType, ItemType.NON_FOOD)
                        .eq(PreEntryItem::getProcessStatus, PreEntryStatus.CONFIRMED_NON_FOOD)
                        .orderByDesc(PreEntryItem::getPreId));
        List<NonFoodItemView> list = itemPage.getRecords().stream().map(item -> {
            NonFoodItemView view = new NonFoodItemView();
            view.setPreId(item.getPreId());
            view.setRawName(item.getRawName());
            view.setQuantity(scale(item.getQuantity()));
            view.setUnit(item.getUnit());
            view.setPrice(scale(item.getPrice()));
            view.setConfirmedAt(confirmedAt.get(item.getBatchId()));
            return view;
        }).toList();
        return Page.of(list, itemPage.getTotal());
    }

    @Override
    @Transactional
    public ConfirmationView confirm(Actor actor, ConfirmBatchCommand cmd) {
        if (cmd == null || cmd.getBatchId() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "批次编号不能为空");
        }
        PreEntryBatch batch = batchMapper.lockOwned(cmd.getBatchId(), actor.userId());
        if (batch == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        List<PreEntryItem> items = listItems(batch.getId());
        if (batch.getConfirmedAt() != null) {
            List<Long> preIds = items.stream().map(PreEntryItem::getPreId).toList();
            if (preIds.isEmpty()) {
                return confirmationView(batch, items, List.of(), List.of());
            }
            // 以后补价会补建账单，重试只返回首次确认时就产生支出的条目。
            List<Long> paidPreIds = items.stream()
                    .filter(item -> item.getPrice().signum() > 0)
                    .map(PreEntryItem::getPreId)
                    .toList();
            return confirmationView(batch, items,
                    inventoryService.confirmedFoodIds(actor.userId(), preIds),
                    paidPreIds.isEmpty() ? List.of() : ledgerService.confirmedExpenseIds(actor.userId(), paidPreIds));
        }

        LocalDate purchaseDate = batch.getPurchaseDate();
        if (!items.isEmpty() && purchaseDate == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请先补填购买日期");
        }
        boolean hasReview = items.stream().anyMatch(i -> i.getProcessStatus() == PreEntryStatus.REVIEW);
        boolean totalUnchecked = Boolean.TRUE.equals(batch.getTotalWarning())
                && !Boolean.TRUE.equals(cmd.getTotalReviewed());
        if (hasReview || totalUnchecked) {
            throw new BizException(ErrorCode.REVIEW_REQUIRED);
        }

        List<Long> foodIds = new ArrayList<>();
        List<Long> expenseIds = new ArrayList<>();
        int foodCount = 0;
        int nonFoodCount = 0;
        for (PreEntryItem item : items) {
            if (item.getProcessStatus() != PreEntryStatus.PENDING) {
                continue;
            }
            validateConfirmItem(item);
            if (item.getItemType() == ItemType.FOOD) {
                FoodView food = inventoryService.acceptConfirmed(new ConfirmedFood(
                        actor.userId(), item.getPreId(), item.getDictId(), item.getRawName(),
                        item.getCategory(), item.getStorageZone(), item.getQuantity(), item.getUnit(),
                        scale(item.getPrice()), purchaseDate, item.getExpireDate()));
                foodIds.add(food.getFoodId());
                if (food.getExpenseId() != null) {
                    expenseIds.add(food.getExpenseId());
                }
                item.setProcessStatus(PreEntryStatus.CONFIRMED_FOOD);
                foodCount++;
            } else {
                if (item.getPrice() != null && item.getPrice().compareTo(BigDecimal.ZERO) > 0) {
                    expenseIds.add(ledgerService.record(new ExpenseCommand(
                            actor.userId(), null, item.getPreId(), ItemType.NON_FOOD,
                            item.getCategory(), scale(item.getPrice()), purchaseDate)).expenseId());
                }
                item.setProcessStatus(PreEntryStatus.CONFIRMED_NON_FOOD);
                nonFoodCount++;
            }
            itemMapper.updateById(item);
        }

        boolean shopping = batch.getSource() == PreEntrySource.SHOPPING_LIST;
        batch.setConfirmedAt(LocalDateTime.now(clock).withNano(0));
        // 采购来源键只用于待确认批次防重，删掉的清单项之后可按同一组合再次转入。
        batchMapper.update(null, new LambdaUpdateWrapper<PreEntryBatch>()
                .eq(PreEntryBatch::getId, batch.getId())
                .set(PreEntryBatch::getConfirmedAt, batch.getConfirmedAt())
                .set(PreEntryBatch::getUpdatedAt, batch.getConfirmedAt())
                .set(Boolean.TRUE.equals(cmd.getTotalReviewed()), PreEntryBatch::getTotalReviewed, true)
                .set(shopping, PreEntryBatch::getSourceRef, null));

        if (shopping) {
            List<Long> sourceItemIds = items.stream().map(PreEntryItem::getShoppingItemId).toList();
            eventPublisher.publish(new BatchConfirmed(batch.getId(), actor.userId(), sourceItemIds));
        }
        return confirmationView(batch, items, foodIds, expenseIds);
    }

    @Override
    public void archive(LocalDate today) {
        JobLease lease = jobRunService.beginJob(new JobCommand(JOB_J4, today));
        if (lease == null) {
            return;
        }
        try {
            ConfigSnapshot config = configReader.readConfig();
            int imageDays = config.intValue(ConfigSnapshot.RECEIPT_IMAGE_RETENTION_DAYS);
            int archiveDays = config.intValue(ConfigSnapshot.PRE_ENTRY_ARCHIVE_DAYS);
            LocalDateTime imageCutoff = today.minusDays(imageDays).atStartOfDay();
            LocalDateTime archiveCutoff = today.minusDays(archiveDays).atStartOfDay();

            int imagesDeleted = 0;
            List<PreEntryBatch> withImages = batchMapper.selectList(new LambdaQueryWrapper<PreEntryBatch>()
                    .isNotNull(PreEntryBatch::getReceiptObjectKey)
                    .lt(PreEntryBatch::getCreatedAt, imageCutoff));
            for (PreEntryBatch batch : withImages) {
                fileStore.delete(batch.getReceiptObjectKey());
                batchMapper.update(null, new LambdaUpdateWrapper<PreEntryBatch>()
                        .eq(PreEntryBatch::getId, batch.getId())
                        .set(PreEntryBatch::getReceiptObjectKey, null));
                imagesDeleted++;
            }

            List<PreEntryBatch> archived = batchMapper.selectList(new LambdaQueryWrapper<PreEntryBatch>()
                    .isNotNull(PreEntryBatch::getConfirmedAt)
                    .lt(PreEntryBatch::getConfirmedAt, archiveCutoff));
            for (PreEntryBatch batch : archived) {
                itemMapper.delete(new LambdaQueryWrapper<PreEntryItem>()
                        .eq(PreEntryItem::getBatchId, batch.getId()));
                batchMapper.deleteById(batch.getId());
            }
            jobRunService.finishJob(lease, JobStatus.SUCCESS,
                    "images=" + imagesDeleted + ",batches=" + archived.size());
        } catch (RuntimeException e) {
            jobRunService.finishJob(lease, JobStatus.FAILED, e.getMessage());
            throw e;
        }
    }

    private PreEntryBatch requireEditableBatch(Actor actor, Long batchId) {
        PreEntryBatch batch = batchMapper.lockOwned(batchId, actor.userId());
        if (batch == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (batch.getConfirmedAt() != null) {
            throw new BizException(ErrorCode.BATCH_CONFIRMED);
        }
        return batch;
    }

    private PreEntryItem requireItem(Actor actor, Long batchId, Long preId) {
        PreEntryItem item = itemMapper.selectById(preId);
        if (item == null || !item.getUserId().equals(actor.userId())
                || !item.getBatchId().equals(batchId)
                || item.getProcessStatus() == PreEntryStatus.DELETED) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return item;
    }

    private PreEntryBatch findBySource(Long userId, PreEntrySource source, String sourceRef) {
        return batchMapper.selectOne(new LambdaQueryWrapper<PreEntryBatch>()
                .eq(PreEntryBatch::getUserId, userId)
                .eq(PreEntryBatch::getSource, source)
                .eq(PreEntryBatch::getSourceRef, sourceRef));
    }

    private List<PreEntryItem> listItems(Long batchId) {
        return itemMapper.selectList(new LambdaQueryWrapper<PreEntryItem>()
                .eq(PreEntryItem::getBatchId, batchId)
                .ne(PreEntryItem::getProcessStatus, PreEntryStatus.DELETED)
                .orderByAsc(PreEntryItem::getPreId));
    }

    private BatchView toView(PreEntryBatch batch) {
        return toView(batch, listItems(batch.getId()));
    }

    private BatchView toView(PreEntryBatch batch, List<PreEntryItem> items) {
        BatchView view = new BatchView();
        view.setBatchId(batch.getId());
        view.setSource(batch.getSource());
        view.setPurchaseDate(batch.getPurchaseDate());
        view.setTotalAmount(scale(batch.getTotalAmount()));
        view.setItemsAmount(itemsAmount(items));
        view.setTotalWarning(Boolean.TRUE.equals(batch.getTotalWarning()));
        view.setTotalReviewed(Boolean.TRUE.equals(batch.getTotalReviewed()));
        view.setFilteredCount(batch.getFilteredCount());
        view.setConfirmedAt(batch.getConfirmedAt());
        List<BatchView.ItemView> itemViews = new ArrayList<>();
        for (PreEntryItem item : items) {
            if (item.getProcessStatus() == PreEntryStatus.DELETED) {
                continue;
            }
            BatchView.ItemView itemView = new BatchView.ItemView();
            itemView.setPreId(item.getPreId());
            itemView.setRawName(item.getRawName());
            itemView.setItemType(item.getItemType());
            itemView.setCategory(item.getCategory());
            itemView.setQuantity(scale(item.getQuantity()));
            itemView.setUnit(item.getUnit());
            itemView.setPrice(scale(item.getPrice()));
            itemView.setStorageZone(item.getStorageZone());
            itemView.setExpireDate(item.getExpireDate());
            itemView.setConfidence(item.getConfidence());
            itemView.setProcessStatus(item.getProcessStatus());
            itemView.setDictMatched(item.getDictId() != null);
            itemViews.add(itemView);
        }
        view.setItems(itemViews);
        return view;
    }

    private ConfirmationView confirmationView(PreEntryBatch batch, List<PreEntryItem> items,
                                              List<Long> foodIds, List<Long> expenseIds) {
        ConfirmationView view = new ConfirmationView();
        view.setBatchId(batch.getId());
        view.setConfirmedAt(batch.getConfirmedAt());
        view.setFoodCount((int) items.stream()
                .filter(i -> i.getProcessStatus() == PreEntryStatus.CONFIRMED_FOOD).count());
        view.setNonFoodCount((int) items.stream()
                .filter(i -> i.getProcessStatus() == PreEntryStatus.CONFIRMED_NON_FOOD).count());
        view.setFoodIds(foodIds);
        view.setExpenseIds(expenseIds);
        return view;
    }

    private PreEntryItem fromBarcode(BillPayload payload, LocalDate today) {
        if (payload.getName() == null || payload.getName().isBlank()) {
            return null;
        }
        Optional<DictionaryView> dict = sysadminService.match(payload.getName().trim());
        PreEntryItem item = new PreEntryItem();
        item.setRawName(payload.getName().trim());
        item.setDictId(dict.map(DictionaryView::dictId).orElse(null));
        item.setItemType(dict.map(DictionaryView::itemType)
                .orElse(payload.getItemType() != null ? payload.getItemType() : ItemType.FOOD));
        item.setCategory(dict.map(DictionaryView::category)
                .orElse(payload.getCategoryHint() != null ? payload.getCategoryHint()
                        : item.getItemType() == ItemType.FOOD ? Category.OTHER_FOOD : Category.HOUSEHOLD));
        item.setQuantity(scale(payload.getNetContent() == null ? BigDecimal.ONE : payload.getNetContent()));
        item.setUnit(payload.getUnit() != null ? payload.getUnit()
                : dict.map(DictionaryView::baseUnit).orElse(Unit.PIECE));
        item.setPrice(scale(payload.getRefPrice()));
        item.setConfidence(null);
        applyFoodDefaults(item, dict, today);
        if (item.getItemType() == ItemType.FOOD && payload.getShelfLifeDays() != null) {
            item.setExpireDate(today.plusDays(payload.getShelfLifeDays()));
        }
        item.setProcessStatus(reviewNeeded(item, dict) ? PreEntryStatus.REVIEW : PreEntryStatus.PENDING);
        return item;
    }

    private PreEntryItem fromBillRow(BillPayload.Item row, LocalDate purchaseDate) {
        if (row == null || row.getRawName() == null || row.getRawName().isBlank()
                || row.getQuantity() == null || row.getQuantity().compareTo(BigDecimal.ZERO) <= 0
                || row.getAmount() == null || row.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            return null;
        }
        Optional<DictionaryView> dict = sysadminService.match(row.getRawName().trim());
        PreEntryItem item = new PreEntryItem();
        item.setRawName(row.getRawName().trim());
        item.setDictId(dict.map(DictionaryView::dictId).orElse(null));
        item.setItemType(dict.map(DictionaryView::itemType).orElse(ItemType.FOOD));
        item.setCategory(dict.map(DictionaryView::category).orElse(Category.OTHER_FOOD));
        item.setQuantity(scale(row.getQuantity()));
        item.setUnit(row.getUnit() != null ? row.getUnit()
                : dict.map(DictionaryView::baseUnit).orElse(Unit.PIECE));
        item.setPrice(scale(row.getAmount()));
        item.setConfidence(null);
        applyFoodDefaults(item, dict, purchaseDate);
        item.setProcessStatus(reviewNeeded(item, dict) ? PreEntryStatus.REVIEW : PreEntryStatus.PENDING);
        return item;
    }

    /** 食材按字典默认分区与保质期预填；非食材不设分区与过期日。 */
    private void applyFoodDefaults(PreEntryItem item, Optional<DictionaryView> dict, LocalDate purchaseDate) {
        if (item.getItemType() != ItemType.FOOD) {
            item.setStorageZone(null);
            item.setExpireDate(null);
            return;
        }
        if (dict.isEmpty()) {
            return;
        }
        DictionaryView d = dict.get();
        StorageZone zone = item.getStorageZone() != null ? item.getStorageZone() : d.defaultZone();
        item.setStorageZone(zone);
        if (item.getExpireDate() == null && zone != null && purchaseDate != null) {
            Integer days = switch (zone) {
                case FRIDGE -> d.fridgeDefaultDays();
                case FREEZER -> d.freezerDefaultDays();
                case AMBIENT -> d.ambientDefaultDays();
            };
            if (days != null && days > 0) {
                item.setExpireDate(purchaseDate.plusDays(days));
            }
        }
    }

    private static boolean reviewNeeded(PreEntryItem item, Optional<DictionaryView> dict) {
        if (dict.isEmpty()) {
            return true;
        }
        return item.getItemType() == ItemType.FOOD
                && (item.getStorageZone() == null || item.getExpireDate() == null);
    }

    private void validateConfirmItem(PreEntryItem item) {
        boolean incomplete = item.getItemType() == null || item.getCategory() == null
                || item.getQuantity() == null || item.getQuantity().compareTo(BigDecimal.ZERO) <= 0
                || item.getUnit() == null || item.getPrice() == null
                || item.getPrice().compareTo(BigDecimal.ZERO) < 0;
        if (item.getItemType() == ItemType.FOOD) {
            incomplete = incomplete || item.getStorageZone() == null || item.getExpireDate() == null;
        }
        if (incomplete) {
            throw new BizException(ErrorCode.PARAM_INVALID, "存在未填写完整的条目，请先核对");
        }
        if (item.getQuantity().compareTo(MAX_ITEM_VALUE) > 0 || item.getPrice().compareTo(MAX_ITEM_VALUE) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "条目数量和金额均不能超过 99999");
        }
    }

    private void saveBatchReview(PreEntryBatch batch, List<PreEntryItem> items) {
        boolean warning = totalWarning(batch.getTotalAmount(), itemsAmount(items));
        batch.setTotalWarning(warning);
        batch.setUpdatedAt(LocalDateTime.now(clock));
        batchMapper.update(null, new LambdaUpdateWrapper<PreEntryBatch>()
                .eq(PreEntryBatch::getId, batch.getId())
                .set(PreEntryBatch::getPurchaseDate, batch.getPurchaseDate())
                .set(PreEntryBatch::getTotalWarning, warning)
                .set(PreEntryBatch::getUpdatedAt, batch.getUpdatedAt()));
    }

    private static BigDecimal itemsAmount(List<PreEntryItem> items) {
        BigDecimal sum = ZERO;
        for (PreEntryItem item : items) {
            if (item.getProcessStatus() != PreEntryStatus.DELETED && item.getPrice() != null) {
                sum = sum.add(item.getPrice());
            }
        }
        return scale(sum);
    }

    private static boolean totalWarning(BigDecimal totalAmount, BigDecimal itemsAmount) {
        if (totalAmount == null) {
            return false;
        }
        return itemsAmount.subtract(totalAmount).abs().compareTo(totalAmount.multiply(WARN_RATIO)) > 0;
    }

    private static String payerRef(Long userId) {
        return "USER-" + userId;
    }

    private static String shoppingSourceRef(List<ShoppingBatchCommand.ItemSnapshot> items) {
        String joined = items.stream()
                .map(item -> String.valueOf(item.getItemId()))
                .sorted()
                .collect(Collectors.joining("-"));
        String ref = "SHOP-" + joined;
        return ref.length() <= 128 ? ref : "SHOP-" + Integer.toUnsignedString(joined.hashCode(), 16);
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }
}
