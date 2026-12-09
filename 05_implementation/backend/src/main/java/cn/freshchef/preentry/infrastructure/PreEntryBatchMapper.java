package cn.freshchef.preentry.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.preentry.domain.PreEntryBatch;
import org.apache.ibatis.annotations.Mapper;

/** pre_entry_batch 的数据访问；只有 preentry 模块可以使用（唯一写入模块）。 */
@Mapper
public interface PreEntryBatchMapper extends BaseMapper<PreEntryBatch> {
}
