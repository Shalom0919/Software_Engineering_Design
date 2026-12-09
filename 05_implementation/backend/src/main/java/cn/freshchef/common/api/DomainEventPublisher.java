package cn.freshchef.common.api;

import cn.freshchef.common.event.DomainEvent;

/**
 * 进程内同步领域事件发布；监听器异常向上传播，使发布方事务回滚。
 */
public interface DomainEventPublisher {

    /** 发布进程内同步事件；关键写入监听器异常向上传播，统一事务回滚。 */
    void publish(DomainEvent event);
}
