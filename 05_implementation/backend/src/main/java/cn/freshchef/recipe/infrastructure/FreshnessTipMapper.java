package cn.freshchef.recipe.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.recipe.domain.FreshnessTip;
import org.apache.ibatis.annotations.Mapper;

/** freshness_tip 的数据访问；只有 recipe 模块可以使用（唯一写入模块）。 */
@Mapper
public interface FreshnessTipMapper extends BaseMapper<FreshnessTip> {
}
