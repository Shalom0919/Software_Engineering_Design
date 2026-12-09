package cn.freshchef.ledger.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 对应表 expense_record（详细设计第 3 章 ExpenseRecord）。 */
@Getter
@Setter
@TableName(value = "expense_record")
public class ExpenseRecord extends BaseEntity {

    /** foodId、preEntryItemId 可空，关联来源应唯一（与 expenseId、userId、foodId、preEntryItemId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long expenseId;

    /** foodId、preEntryItemId 可空，关联来源应唯一（与 expenseId、userId、foodId、preEntryItemId 共用说明） */
    private Long userId;

    /** foodId、preEntryItemId 可空，关联来源应唯一（与 expenseId、userId、foodId、preEntryItemId 共用说明） */
    private Long foodId;

    /** foodId、preEntryItemId 可空，关联来源应唯一（与 expenseId、userId、foodId、preEntryItemId 共用说明） */
    private Long preEntryItemId;

    /** 食品与日用双轨（与 expenseType、category 共用说明） */
    private ItemType expenseType;

    /** 食品与日用双轨（与 expenseType、category 共用说明） */
    private Category category;

    /** 金额和固定记账月份（与 amount、purchaseDate 共用说明） */
    private BigDecimal amount;

    /** 金额和固定记账月份（与 amount、purchaseDate 共用说明） */
    private LocalDate purchaseDate;

    /** 用户内唯一的业务来源键，用于幂等补建 */
    private String sourceKey;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
