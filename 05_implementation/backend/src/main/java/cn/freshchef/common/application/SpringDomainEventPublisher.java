package cn.freshchef.common.application;

import cn.freshchef.common.api.DomainEventPublisher;
import cn.freshchef.common.event.DomainEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** 基于 Spring 同步事件的发布实现：监听器与发布者在同一线程、同一事务内，监听失败整体回滚。 */
@Component
public class SpringDomainEventPublisher implements DomainEventPublisher {

    private final ApplicationEventPublisher publisher;

    public SpringDomainEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(DomainEvent event) {
        publisher.publishEvent(event);
    }
}
