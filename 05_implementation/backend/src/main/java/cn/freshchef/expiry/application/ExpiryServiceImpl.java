package cn.freshchef.expiry.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.expiry.api.ExpiryService;
import cn.freshchef.expiry.api.ExpirySummary;
import org.springframework.stereotype.Service;

/** ExpiryService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class ExpiryServiceImpl implements ExpiryService {

    @Override
    public void migrateDay(LocalDate day) {
        throw new NotImplementedYetException("ExpiryService.migrateDay");
    }

    @Override
    public void remindDue(LocalDateTime now) {
        throw new NotImplementedYetException("ExpiryService.remindDue");
    }

    @Override
    public void recover(LocalDateTime now) {
        throw new NotImplementedYetException("ExpiryService.recover");
    }

    @Override
    public ExpirySummary summarize(Actor actor) {
        throw new NotImplementedYetException("ExpiryService.summarize");
    }
}
