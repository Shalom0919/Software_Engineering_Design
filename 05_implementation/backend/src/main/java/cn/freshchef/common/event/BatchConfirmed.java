package cn.freshchef.common.event;

import java.util.List;

/**
 * 预录入批次已确认（X10）：preentry 在确认事务内发布，shopping 订阅后把来源清单项置为 STOCKED。
 *
 * @param batchId       批次编号
 * @param userId        用户编号
 * @param sourceItemIds 来源清单项编号（来源不是采购清单时为空列表）
 */
public record BatchConfirmed(Long batchId, Long userId, List<Long> sourceItemIds) implements DomainEvent {
}
