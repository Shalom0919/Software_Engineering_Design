package cn.freshchef.report.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.report.domain.MonthlyReport;
import org.apache.ibatis.annotations.Mapper;

/** monthly_report 的数据访问；只有 report 模块可以使用（唯一写入模块）。 */
@Mapper
public interface MonthlyReportMapper extends BaseMapper<MonthlyReport> {
}
