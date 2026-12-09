package cn.freshchef.sysadmin.application;

import java.util.Optional;
import cn.freshchef.auth.api.AccountStateCommand;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.sysadmin.api.AccountPage;
import cn.freshchef.sysadmin.api.AccountQuery;
import cn.freshchef.sysadmin.api.AuditQuery;
import cn.freshchef.sysadmin.api.AuditView;
import cn.freshchef.sysadmin.api.ConfigCommand;
import cn.freshchef.sysadmin.api.DictionaryCommand;
import cn.freshchef.sysadmin.api.DictionaryQuery;
import cn.freshchef.sysadmin.api.DictionaryView;
import cn.freshchef.sysadmin.api.FoodDictItemView;
import cn.freshchef.sysadmin.api.SystemAdminService;
import org.springframework.stereotype.Service;

/** SystemAdminService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class SystemAdminServiceImpl implements SystemAdminService {

    @Override
    public void changeAccount(Actor admin, AccountStateCommand cmd) {
        throw new NotImplementedYetException("SystemAdminService.changeAccount");
    }

    @Override
    public AccountPage listAccounts(Actor admin, AccountQuery query) {
        throw new NotImplementedYetException("SystemAdminService.listAccounts");
    }

    @Override
    public ConfigSnapshot updateConfig(Actor admin, ConfigCommand cmd) {
        throw new NotImplementedYetException("SystemAdminService.updateConfig");
    }

    @Override
    public void resetConfig(Actor admin) {
        throw new NotImplementedYetException("SystemAdminService.resetConfig");
    }

    @Override
    public FoodDictItemView saveDictionary(Actor admin, DictionaryCommand cmd) {
        throw new NotImplementedYetException("SystemAdminService.saveDictionary");
    }

    @Override
    public Page<DictionaryView> listDictionary(Actor admin, DictionaryQuery query) {
        throw new NotImplementedYetException("SystemAdminService.listDictionary");
    }

    @Override
    public void deleteDictionary(Actor admin, Long dictId) {
        throw new NotImplementedYetException("SystemAdminService.deleteDictionary");
    }

    @Override
    public Optional<DictionaryView> match(String rawName) {
        throw new NotImplementedYetException("SystemAdminService.match");
    }

    @Override
    public Page<AuditView> queryAudit(Actor admin, AuditQuery query) {
        throw new NotImplementedYetException("SystemAdminService.queryAudit");
    }
}
