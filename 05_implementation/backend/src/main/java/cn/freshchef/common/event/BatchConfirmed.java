package cn.freshchef.common.event;

import java.util.List;

/**
 * 预录入批次已确认（X10）：preentry 在确认事务内发布，shopping 更新确认项并解除已删项的关联。
 *
 * @param batchId       批次编号
 * @param userId        用户编号
 * @param sourceItemIds 实际确认的来源清单项编号，若全部删除则为空列表
 */
public record BatchConfirmed(Long batchId, Long userId, List<Long> sourceItemIds) implements DomainEvent {
}
