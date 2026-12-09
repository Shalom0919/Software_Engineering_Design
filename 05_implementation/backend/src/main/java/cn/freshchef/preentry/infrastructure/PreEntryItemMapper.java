package cn.freshchef.preentry.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.preentry.domain.PreEntryItem;
import org.apache.ibatis.annotations.Mapper;

/** pre_entry_item 的数据访问；只有 preentry 模块可以使用（唯一写入模块）。 */
@Mapper
public interface PreEntryItemMapper extends BaseMapper<PreEntryItem> {
}
