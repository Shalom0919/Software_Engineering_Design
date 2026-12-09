package cn.freshchef.ledger.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.ledger.domain.ExpenseRecord;
import org.apache.ibatis.annotations.Mapper;

/** expense_record 的数据访问；只有 ledger 模块可以使用（唯一写入模块）。 */
@Mapper
public interface ExpenseRecordMapper extends BaseMapper<ExpenseRecord> {
}
