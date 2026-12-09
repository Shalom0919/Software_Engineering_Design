package cn.freshchef.community.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.freshchef.community.domain.ReportTicket;
import org.apache.ibatis.annotations.Mapper;

/** report_ticket 的数据访问；只有 community 模块可以使用（唯一写入模块）。 */
@Mapper
public interface ReportTicketMapper extends BaseMapper<ReportTicket> {
}
