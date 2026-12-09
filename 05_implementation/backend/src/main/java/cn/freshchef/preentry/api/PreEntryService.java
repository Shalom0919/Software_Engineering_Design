package cn.freshchef.preentry.api;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.integration.api.BillQuery;

/**
 * preentry 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface PreEntryService {

    /** 事务外调用 BillGateway；格式过滤、字典分类与总额校验后持久化批次及条目。 */
    BatchView importBill(Actor actor, ImportCommand cmd);

    /** 通过 integration 的共享额度入口识别；执行三层校验并生成预录入，不直接入库。 */
    BatchView recognizeReceipt(Actor actor, ReceiptCommand cmd);

    /** shopping 传入来源项快照；同一确认请求幂等建立 SHOPPING_LIST 批次。 */
    BatchView fromShopping(ShoppingBatchCommand cmd);

    /** 先锁批次；已确认批次不可修改，校对 REVIEW 条目后置 PENDING，递增修订号。 */
    BatchView reviseItem(Actor actor, ReviseItemCommand cmd);

    /** 条目置 DELETED 并递增修订号（API-PRE-06）。 */
    BatchView deleteItem(Actor actor, Long batchId, Long preId, Long revision);

    /** 返回批次、条目与重新计算的合计告警（API-PRE-03）。 */
    BatchView getBatch(Actor actor, Long batchId);

    /** 按是否确认分页（API-PRE-07）。 */
    Page<BatchSummary> listBatches(Actor actor, BatchQuery query);

    /** 事务外经 BillGateway 列出模拟账单并标注已导入（API-PRE-08）。 */
    List<BillSummary> listBills(Actor actor, BillQuery query);

    /** 按批次确认月份列出已确认日用品（API-PRE-09）。 */
    Page<NonFoodItemView> listNonFood(Actor actor, YearMonth month, PageQuery page);

    /** 锁批次、校验修订/总额/条目；食品经 inventory 入库记账、日用品经 ledger 记账；同步发布确认事件。 */
    ConfirmationView confirm(Actor actor, ConfirmBatchCommand cmd);

    /** J4 按保留期归档已确认记录并调用 FileStore 清理原图；幂等记录每项处理结果。 */
    void archive(LocalDate today);
}
