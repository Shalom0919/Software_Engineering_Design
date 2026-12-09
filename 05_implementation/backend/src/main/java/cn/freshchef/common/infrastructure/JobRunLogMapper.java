package cn.freshchef.common.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.common.domain.JobRunLog;
import org.apache.ibatis.annotations.Mapper;

/** job_run_log 的数据访问；只有 common 模块可以使用（唯一写入模块）。 */
@Mapper
public interface JobRunLogMapper extends BaseMapper<JobRunLog> {
}
