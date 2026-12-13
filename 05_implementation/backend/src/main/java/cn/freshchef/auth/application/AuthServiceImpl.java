package cn.freshchef.auth.application;

import cn.freshchef.auth.api.AccountStateCommand;
import cn.freshchef.auth.api.AccountSummary;
import cn.freshchef.auth.api.AuthService;
import cn.freshchef.auth.api.CredentialsCommand;
import cn.freshchef.auth.api.LoginCommand;
import cn.freshchef.auth.api.RegisterCommand;
import cn.freshchef.auth.api.SecurityView;
import cn.freshchef.auth.api.SessionView;
import cn.freshchef.auth.domain.AccountRow;
import cn.freshchef.auth.infrastructure.AccountRowMapper;
import cn.freshchef.auth.infrastructure.SessionStore;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.AuditCommand;
import cn.freshchef.common.api.AuditWriter;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.DomainEventPublisher;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.event.RecipientBound;
import cn.freshchef.integration.api.WechatGateway;
import cn.freshchef.profile.api.ProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 账号、登录风控与会话（详细设计 4.1.1、6.1）。 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRowMapper mapper;
    private final SessionStore sessions;
    private final ProfileService profileService;
    private final WechatGateway wechatGateway;
    private final ConfigReader configReader;
    private final AuditWriter auditWriter;
    private final DomainEventPublisher events;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(AccountRowMapper mapper, SessionStore sessions, ProfileService profileService,
                           WechatGateway wechatGateway, ConfigReader configReader, AuditWriter auditWriter,
                           DomainEventPublisher events, TransactionTemplate tx, Clock clock) {
        this.mapper = mapper;
        this.sessions = sessions;
        this.profileService = profileService;
        this.wechatGateway = wechatGateway;
        this.configReader = configReader;
        this.auditWriter = auditWriter;
        this.events = events;
        this.tx = tx;
        this.clock = clock;
    }

    /** 失败计数、锁定与失败审计在抛出业务错误时照常提交（详细设计 6.1）。 */
    @Override
    @Transactional(noRollbackFor = BizException.class)
    public SessionView login(LoginCommand cmd) {
        String action = cmd.isAdminEntry() ? "LOGIN_ADMIN" : "LOGIN_PWD";
        AccountRow row = mapper.selectByUsername(cmd.getUsername());
        if (row == null) {
            audit(null, action, "username:" + cmd.getUsername(), false);
            throw new BizException(ErrorCode.BAD_CREDENTIALS, "用户名或密码错误");
        }
        if (row.getAccountStatus() == AccountStatus.BANNED) {
            audit(row.getUserId(), action, target(row), false);
            throw new BizException(ErrorCode.ACCOUNT_BANNED);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (row.getAccountStatus() == AccountStatus.LOCKED) {
            if (row.getLockUntil() != null && row.getLockUntil().isAfter(now)) {
                audit(row.getUserId(), action, target(row), false);
                throw locked(row.getLockUntil());
            }
            row.setAccountStatus(AccountStatus.NORMAL);
            row.setFailedCount(0);
            row.setLockUntil(null);
            mapper.update(null, new LambdaUpdateWrapper<AccountRow>().eq(AccountRow::getUserId, row.getUserId())
                    .set(AccountRow::getAccountStatus, AccountStatus.NORMAL)
                    .set(AccountRow::getFailedCount, 0)
                    .set(AccountRow::getLockUntil, null));
        }
        if (row.getPasswordHash() == null || !encoder.matches(cmd.getPassword(), row.getPasswordHash())) {
            throw wrongPassword(row, action, now);
        }
        boolean roleFits = cmd.isAdminEntry() ? row.getRole() != Role.USER : row.getRole() == Role.USER;
        if (!roleFits) {
            audit(row.getUserId(), action, target(row), false);
            throw new BizException(ErrorCode.ENTRY_ROLE_MISMATCH, cmd.isAdminEntry()
                    ? "普通用户请使用小程序登录" : "管理员账号请使用管理工作台登录");
        }
        if (row.getFailedCount() != null && row.getFailedCount() > 0) {
            mapper.update(null, new LambdaUpdateWrapper<AccountRow>().eq(AccountRow::getUserId, row.getUserId())
                    .set(AccountRow::getFailedCount, 0));
        }
        audit(row.getUserId(), action, target(row), true);
        SessionView view = new SessionView();
        view.setToken(sessions.create(row.getUserId(), row.getRole()));
        view.setUserId(row.getUserId());
        view.setRole(row.getRole());
        if (cmd.isAdminEntry()) {
            view.setUsername(row.getUsername());
        } else {
            view.setNickname(profileService.getOwned(row.getUserId()).nickname());
            view.setPasswordSet(true);
            view.setWechatBound(row.getOpenId() != null);
        }
        return view;
    }

    /** 外部调用在事务外，建号与偏好初始化在同一事务内。 */
    @Override
    public SessionView loginWechat(String code) {
        String openId = wechatGateway.exchangeCode(code).getOpenId();
        SessionView view = tx.execute(status -> {
            AccountRow row = mapper.selectByOpenId(openId);
            SessionView v = new SessionView();
            v.setNewAccount(row == null);
            if (row == null) {
                row = newAccount(null, null, openId);
                String nickname = "微信用户" + (1000 + RANDOM.nextInt(9000));
                profileService.initialize(row.getUserId(), nickname);
                events.publish(new RecipientBound(row.getUserId(), openId));
                audit(row.getUserId(), "REGISTER_WECHAT", target(row), true);
                v.setNickname(nickname);
            } else {
                if (row.getAccountStatus() == AccountStatus.BANNED) {
                    throw new BizException(ErrorCode.ACCOUNT_BANNED);
                }
                v.setNickname(profileService.getOwned(row.getUserId()).nickname());
            }
            audit(row.getUserId(), "LOGIN_WECHAT", target(row), true);
            v.setUserId(row.getUserId());
            v.setNeedSetPassword(row.getPasswordHash() == null);
            return v;
        });
        view.setToken(sessions.create(view.getUserId(), Role.USER));
        return view;
    }

    @Override
    @Transactional
    public Long register(RegisterCommand cmd) {
        if (mapper.selectByUsername(cmd.getUsername()) != null) {
            throw new BizException(ErrorCode.USERNAME_TAKEN);
        }
        AccountRow row;
        try {
            row = newAccount(cmd.getUsername(), encoder.encode(cmd.getPassword()), null);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.USERNAME_TAKEN);
        }
        String nickname = cmd.getNickname() == null || cmd.getNickname().isBlank() ? cmd.getUsername() : cmd.getNickname();
        profileService.initialize(row.getUserId(), nickname);
        audit(row.getUserId(), "REGISTER", target(row), true);
        return row.getUserId();
    }

    @Override
    public void bindWechat(Actor actor, String code) {
        String openId = wechatGateway.exchangeCode(code).getOpenId();
        tx.executeWithoutResult(status -> {
            AccountRow owner = mapper.selectByOpenId(openId);
            if (owner != null && !owner.getUserId().equals(actor.userId())) {
                throw new BizException(ErrorCode.WECHAT_ALREADY_BOUND);
            }
            if (owner != null) {
                return;
            }
            AccountRow row = requireAccount(actor.userId());
            try {
                mapper.update(null, new LambdaUpdateWrapper<AccountRow>().eq(AccountRow::getUserId, row.getUserId())
                        .set(AccountRow::getOpenId, openId));
            } catch (DuplicateKeyException e) {
                throw new BizException(ErrorCode.WECHAT_ALREADY_BOUND);
            }
            auditWriter.appendAudit(new AuditCommand(actor.userId(), "BIND_WECHAT", target(row),
                    Map.of("wechatBound", row.getOpenId() != null), Map.of("wechatBound", true), true));
            events.publish(new RecipientBound(row.getUserId(), openId));
        });
    }

    @Override
    @Transactional
    public void setCredentials(Actor actor, CredentialsCommand cmd) {
        AccountRow row = requireAccount(actor.userId());
        if (row.getPasswordHash() != null
                && (cmd.getOldPassword() == null || !encoder.matches(cmd.getOldPassword(), row.getPasswordHash()))) {
            throw new BizException(ErrorCode.OLD_PASSWORD_WRONG);
        }
        String username = row.getUsername();
        if (username == null) {
            if (cmd.getUsername() == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "首次设置密码须同时设置登录名");
            }
            if (mapper.selectByUsername(cmd.getUsername()) != null) {
                throw new BizException(ErrorCode.USERNAME_TAKEN);
            }
            username = cmd.getUsername();
        } else if (cmd.getUsername() != null && !cmd.getUsername().equals(username)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "登录名设定后不可修改");
        }
        try {
            mapper.update(null, new LambdaUpdateWrapper<AccountRow>().eq(AccountRow::getUserId, row.getUserId())
                    .set(AccountRow::getUsername, username)
                    .set(AccountRow::getPasswordHash, encoder.encode(cmd.getNewPassword())));
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.USERNAME_TAKEN);
        }
        auditWriter.appendAudit(new AuditCommand(actor.userId(), "SET_CREDENTIALS", target(row),
                Map.of("passwordSet", row.getPasswordHash() != null), Map.of("passwordSet", true), true));
        afterCommit(() -> sessions.deleteAll(row.getUserId()));
    }

    @Override
    @Transactional
    public void changeAccountState(Actor admin, AccountStateCommand cmd) {
        AccountRow row = requireAccount(cmd.getUserId());
        boolean ban = "BAN".equals(cmd.getAction());
        if (ban && row.getUserId().equals(admin.userId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "不能封禁当前登录账号");
        }
        LambdaUpdateWrapper<AccountRow> update = new LambdaUpdateWrapper<AccountRow>()
                .eq(AccountRow::getUserId, row.getUserId());
        if (ban) {
            update.set(AccountRow::getAccountStatus, AccountStatus.BANNED);
        } else {
            update.set(AccountRow::getAccountStatus, AccountStatus.NORMAL)
                    .set(AccountRow::getFailedCount, 0)
                    .set(AccountRow::getLockUntil, null);
        }
        mapper.update(null, update);
        AccountStatus after = ban ? AccountStatus.BANNED : AccountStatus.NORMAL;
        auditWriter.appendAudit(new AuditCommand(admin.userId(), ban ? "ACCOUNT_BAN" : "ACCOUNT_UNBAN", target(row),
                Map.of("accountStatus", row.getAccountStatus()),
                Map.of("accountStatus", after, "reason", cmd.getReason()), true));
        if (ban) {
            afterCommit(() -> sessions.deleteAll(row.getUserId()));
        }
    }

    @Override
    public void logout(String token) {
        sessions.delete(token);
    }

    @Override
    public SecurityView security(Actor actor) {
        AccountRow row = requireAccount(actor.userId());
        return new SecurityView(row.getUsername(), row.getPasswordHash() != null, row.getOpenId() != null);
    }

    @Override
    @Transactional
    public void unbindWechat(Actor actor) {
        AccountRow row = requireAccount(actor.userId());
        if (row.getPasswordHash() == null) {
            throw new BizException(ErrorCode.PASSWORD_REQUIRED_BEFORE_UNBIND);
        }
        if (row.getOpenId() == null) {
            return;
        }
        mapper.update(null, new LambdaUpdateWrapper<AccountRow>().eq(AccountRow::getUserId, row.getUserId())
                .set(AccountRow::getOpenId, null));
        auditWriter.appendAudit(new AuditCommand(actor.userId(), "UNBIND_WECHAT", target(row),
                Map.of("wechatBound", true), Map.of("wechatBound", false), true));
        events.publish(new RecipientBound(row.getUserId(), null));
    }

    @Override
    public Page<AccountSummary> listAccounts(String keyword, Role role, AccountStatus status, PageQuery page) {
        var result = mapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<AccountRow>(page.getPage(), page.getSize()),
                new LambdaQueryWrapper<AccountRow>()
                        .like(keyword != null && !keyword.isBlank(), AccountRow::getUsername, keyword)
                        .eq(role != null, AccountRow::getRole, role)
                        .eq(status != null, AccountRow::getAccountStatus, status)
                        .orderByDesc(AccountRow::getUserId));
        List<AccountSummary> list = result.getRecords().stream()
                .map(r -> new AccountSummary(r.getUserId(), r.getUsername(), r.getRole(), r.getAccountStatus(),
                        r.getLockUntil(), r.getOpenId() != null, r.getCreatedAt()))
                .toList();
        return Page.of(list, result.getTotal());
    }

    private BizException wrongPassword(AccountRow row, String action, LocalDateTime now) {
        ConfigSnapshot config = configReader.readConfig();
        int max = config.intValue(ConfigSnapshot.MAX_LOGIN_ATTEMPTS);
        int failed = (row.getFailedCount() == null ? 0 : row.getFailedCount()) + 1;
        LambdaUpdateWrapper<AccountRow> update = new LambdaUpdateWrapper<AccountRow>()
                .eq(AccountRow::getUserId, row.getUserId());
        audit(row.getUserId(), action, target(row), false);
        if (failed >= max) {
            LocalDateTime until = now.plusMinutes(config.intValue(ConfigSnapshot.LOCK_DURATION_MINUTES));
            mapper.update(null, update.set(AccountRow::getAccountStatus, AccountStatus.LOCKED)
                    .set(AccountRow::getFailedCount, 0)
                    .set(AccountRow::getLockUntil, until));
            audit(row.getUserId(), "ACCOUNT_LOCK", target(row), true);
            return locked(until);
        }
        mapper.update(null, update.set(AccountRow::getFailedCount, failed));
        return new BizException(ErrorCode.BAD_CREDENTIALS, "用户名或密码错误，还可尝试 " + (max - failed) + " 次");
    }

    private static BizException locked(LocalDateTime until) {
        return new BizException(ErrorCode.ACCOUNT_LOCKED, "账号已临时锁定，请于 " + until.format(HH_MM) + " 后重试");
    }

    private AccountRow newAccount(String username, String passwordHash, String openId) {
        AccountRow row = new AccountRow();
        row.setUsername(username);
        row.setPasswordHash(passwordHash);
        row.setOpenId(openId);
        row.setRole(Role.USER);
        row.setAccountStatus(AccountStatus.NORMAL);
        row.setFailedCount(0);
        mapper.insert(row);
        return row;
    }

    private AccountRow requireAccount(Long userId) {
        AccountRow row = mapper.selectById(userId);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return row;
    }

    private void audit(Long operatorId, String action, String target, boolean success) {
        auditWriter.appendAudit(new AuditCommand(operatorId, action, target, null, null, success));
    }

    private static String target(AccountRow row) {
        return "user:" + row.getUserId();
    }

    /** 令牌删除放在事务提交之后，回滚时不误删（详细设计 6.1）。 */
    private static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
