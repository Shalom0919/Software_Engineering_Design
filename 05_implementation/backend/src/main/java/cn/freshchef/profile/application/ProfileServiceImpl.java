package cn.freshchef.profile.application;

import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.profile.api.ProfileCommand;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.profile.api.ProfileView;
import cn.freshchef.profile.api.ReminderTarget;
import cn.freshchef.profile.domain.UserProfile;
import cn.freshchef.profile.infrastructure.UserProfileMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 个人偏好与居家人数（详细设计 4.1.2）。 */
@Service
public class ProfileServiceImpl implements ProfileService {

    private static final int DUE_PAGE_SIZE = 500;

    private final UserProfileMapper mapper;

    public ProfileServiceImpl(UserProfileMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void initialize(Long userId, String nickname) {
        UserProfile row = new UserProfile();
        row.setUserId(userId);
        row.setNickname(nickname);
        row.setHouseholdSize(2);
        row.setAllergies(List.of());
        row.setReminderTime(LocalTime.of(9, 0));
        mapper.insert(row);
    }

    @Override
    public ProfileView getOwned(Long userId) {
        UserProfile row = requireOwned(userId);
        return new ProfileView(row.getNickname(), row.getHouseholdSize(),
                row.getAllergies() == null ? List.of() : row.getAllergies(), row.getReminderTime());
    }

    @Override
    @Transactional
    public ProfileView update(Actor actor, ProfileCommand cmd) {
        UserProfile row = requireOwned(actor.userId());
        UserProfile change = new UserProfile();
        change.setId(row.getId());
        change.setNickname(cmd.getNickname());
        change.setHouseholdSize(cmd.getHouseholdSize());
        change.setAllergies(cmd.getAllergies() == null ? List.of() : cmd.getAllergies());
        change.setReminderTime(cmd.getReminderTime());
        mapper.updateById(change);
        return getOwned(actor.userId());
    }

    @Override
    @Transactional
    public Integer changeHousehold(Actor actor, Integer size) {
        UserProfile change = new UserProfile();
        change.setId(requireOwned(actor.userId()).getId());
        change.setHouseholdSize(size);
        mapper.updateById(change);
        return size;
    }

    @Override
    public Page<ReminderTarget> findDue(LocalDate day, LocalTime time, Long cursor) {
        var page = mapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<UserProfile>(1, DUE_PAGE_SIZE),
                new LambdaQueryWrapper<UserProfile>()
                        .select(UserProfile::getUserId, UserProfile::getReminderTime)
                        .le(UserProfile::getReminderTime, time)
                        .gt(cursor != null, UserProfile::getUserId, cursor)
                        .orderByAsc(UserProfile::getUserId));
        List<ReminderTarget> list = page.getRecords().stream()
                .map(r -> new ReminderTarget(r.getUserId(), r.getReminderTime()))
                .toList();
        return Page.of(list, page.getTotal());
    }

    private UserProfile requireOwned(Long userId) {
        UserProfile row = mapper.selectOne(new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return row;
    }
}
