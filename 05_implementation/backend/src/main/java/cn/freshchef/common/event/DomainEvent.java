package cn.freshchef.common.event;

/**
 * 进程内同步领域事件的标记接口。事件类型定义在 common，生产者只发布；订阅者通过自身服务更新数据，
 * 不引入反向的模块直接依赖。监听器异常向上传播，使发布者的事务整体回滚（详细设计 6.2）。
 */
public interface DomainEvent {
}
