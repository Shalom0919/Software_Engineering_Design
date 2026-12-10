package cn.freshchef.auth.application;

import cn.freshchef.auth.api.AccountStateCommand;
import cn.freshchef.auth.api.AuthService;
import cn.freshchef.auth.api.CredentialsCommand;
import cn.freshchef.auth.api.LoginCommand;
import cn.freshchef.auth.api.RegisterCommand;
import cn.freshchef.auth.api.SecurityView;
import cn.freshchef.auth.api.SessionView;
import cn.freshchef.auth.api.AccountSummary;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.api.NotImplementedYetException;
import org.springframework.stereotype.Service;

/** AuthService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class AuthServiceImpl implements AuthService {

    @Override
    public SessionView login(LoginCommand cmd) {
        throw new NotImplementedYetException("AuthService.login");
    }

    @Override
    public SessionView loginWechat(String code) {
        throw new NotImplementedYetException("AuthService.loginWechat");
    }

    @Override
    public Long register(RegisterCommand cmd) {
        throw new NotImplementedYetException("AuthService.register");
    }

    @Override
    public void bindWechat(Actor actor, String code) {
        throw new NotImplementedYetException("AuthService.bindWechat");
    }

    @Override
    public void setCredentials(Actor actor, CredentialsCommand cmd) {
        throw new NotImplementedYetException("AuthService.setCredentials");
    }

    @Override
    public void changeAccountState(Actor admin, AccountStateCommand cmd) {
        throw new NotImplementedYetException("AuthService.changeAccountState");
    }

    @Override
    public void logout(String token) {
        throw new NotImplementedYetException("AuthService.logout");
    }

    @Override
    public SecurityView security(Actor actor) {
        throw new NotImplementedYetException("AuthService.security");
    }

    @Override
    public void unbindWechat(Actor actor) {
        throw new NotImplementedYetException("AuthService.unbindWechat");
    }

    @Override
    public Page<AccountSummary> listAccounts(String keyword, Role role, AccountStatus status, PageQuery page) {
        throw new NotImplementedYetException("AuthService.listAccounts");
    }
}
