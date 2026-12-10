package cn.freshchef.profile.application;

import java.time.LocalDate;
import java.time.LocalTime;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.profile.api.ProfileCommand;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.profile.api.ProfileView;
import cn.freshchef.profile.api.ReminderTarget;
import org.springframework.stereotype.Service;

/** ProfileService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class ProfileServiceImpl implements ProfileService {

    @Override
    public void initialize(Long userId, String nickname) {
        throw new NotImplementedYetException("ProfileService.initialize");
    }

    @Override
    public ProfileView getOwned(Long userId) {
        throw new NotImplementedYetException("ProfileService.getOwned");
    }

    @Override
    public ProfileView update(Actor actor, ProfileCommand cmd) {
        throw new NotImplementedYetException("ProfileService.update");
    }

    @Override
    public Integer changeHousehold(Actor actor, Integer size) {
        throw new NotImplementedYetException("ProfileService.changeHousehold");
    }

    @Override
    public Page<ReminderTarget> findDue(LocalDate day, LocalTime time, Long cursor) {
        throw new NotImplementedYetException("ProfileService.findDue");
    }
}
