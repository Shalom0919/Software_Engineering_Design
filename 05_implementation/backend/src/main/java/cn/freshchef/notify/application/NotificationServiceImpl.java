package cn.freshchef.notify.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.event.RecipientBound;
import cn.freshchef.notify.api.ExpiryMessage;
import cn.freshchef.notify.api.GrantCommand;
import cn.freshchef.notify.api.NotificationPage;
import cn.freshchef.notify.api.NotificationQuery;
import cn.freshchef.notify.api.NotificationService;
import cn.freshchef.notify.api.ResultMessage;
import cn.freshchef.notify.api.SubscriptionView;
import org.springframework.stereotype.Service;

/** NotificationService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class NotificationServiceImpl implements NotificationService {

    @Override
    public void registerGrant(Actor actor, GrantCommand cmd) {
        throw new NotImplementedYetException("NotificationService.registerGrant");
    }

    @Override
    public void notifyExpiry(ExpiryMessage cmd) {
        throw new NotImplementedYetException("NotificationService.notifyExpiry");
    }

    @Override
    public void saveResult(ResultMessage cmd) {
        throw new NotImplementedYetException("NotificationService.saveResult");
    }

    @Override
    public void onRecipientBound(RecipientBound event) {
        throw new NotImplementedYetException("NotificationService.onRecipientBound");
    }

    @Override
    public void markRead(Actor actor, Long notificationId) {
        throw new NotImplementedYetException("NotificationService.markRead");
    }

    @Override
    public NotificationPage list(Actor actor, NotificationQuery query) {
        throw new NotImplementedYetException("NotificationService.list");
    }

    @Override
    public SubscriptionView subscription(Actor actor) {
        throw new NotImplementedYetException("NotificationService.subscription");
    }
}
