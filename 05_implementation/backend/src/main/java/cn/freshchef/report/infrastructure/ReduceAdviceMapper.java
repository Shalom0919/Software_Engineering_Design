package cn.freshchef.report.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.report.domain.ReduceAdvice;
import org.apache.ibatis.annotations.Mapper;

/** reduce_advice 的数据访问；只有 report 模块可以使用（唯一写入模块）。 */
@Mapper
public interface ReduceAdviceMapper extends BaseMapper<ReduceAdvice> {
}
