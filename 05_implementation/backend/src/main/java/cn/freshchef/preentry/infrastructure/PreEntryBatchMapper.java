package cn.freshchef.preentry.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.preentry.domain.PreEntryBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** pre_entry_batch 的数据访问；只有 preentry 模块可以使用（唯一写入模块）。 */
@Mapper
public interface PreEntryBatchMapper extends BaseMapper<PreEntryBatch> {

    /** 确认时锁定本人的批次行，防止同一批次被重复确认（详细设计 3.2）。 */
    @Select("""
            SELECT * FROM pre_entry_batch
            WHERE id = #{batchId} AND user_id = #{userId} AND deleted = 0
            FOR UPDATE
            """)
    PreEntryBatch lockOwned(@Param("batchId") Long batchId, @Param("userId") Long userId);
}
