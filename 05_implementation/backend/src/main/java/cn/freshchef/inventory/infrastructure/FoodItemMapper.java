package cn.freshchef.inventory.infrastructure;

import cn.freshchef.inventory.domain.FoodItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** food_item 的数据访问；只有 inventory 模块可以使用（唯一写入模块）。 */
@Mapper
public interface FoodItemMapper extends BaseMapper<FoodItem> {

    /** 条件扣减库存，防止余量为负；余量归零时转入指定终态（CONSUMED/DISCARDED）。 */
    @Update("""
            UPDATE food_item
            SET quantity = quantity - #{deduct},
                status = CASE WHEN quantity - #{deduct} = 0 THEN #{zeroStatus} ELSE status END,
                updated_at = #{now}
            WHERE food_id = #{foodId}
              AND user_id = #{userId}
              AND deleted = 0
              AND status NOT IN ('CONSUMED', 'DISCARDED')
              AND quantity >= #{deduct}
            """)
    int deductStock(@Param("foodId") Long foodId,
                    @Param("userId") Long userId,
                    @Param("deduct") BigDecimal deduct,
                    @Param("zeroStatus") String zeroStatus,
                    @Param("now") LocalDateTime now);

    /** J1 按分区批量 CASE 更新非终态食材的日期状态与超期天数（幂等，不分页）。 */
    @Update("""
            UPDATE food_item
            SET status = CASE
                           WHEN expire_date < #{today} THEN 'OVERDUE'
                           WHEN expire_date <= #{urgentCutoff} THEN 'URGENT'
                           WHEN expire_date <= #{nearCutoff} THEN 'NEAR'
                           ELSE 'NORMAL'
                         END,
                overdue_days = CASE
                                 WHEN expire_date < #{today} THEN TIMESTAMPDIFF(DAY, expire_date, #{today})
                                 ELSE 0
                               END,
                updated_at = #{now}
            WHERE deleted = 0
              AND storage_zone = #{zone}
              AND status NOT IN ('CONSUMED', 'DISCARDED')
            """)
    int transitZone(@Param("zone") String zone,
                    @Param("today") LocalDate today,
                    @Param("urgentCutoff") LocalDate urgentCutoff,
                    @Param("nearCutoff") LocalDate nearCutoff,
                    @Param("now") LocalDateTime now);
}
