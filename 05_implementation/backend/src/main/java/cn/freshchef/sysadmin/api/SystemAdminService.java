package cn.freshchef.sysadmin.api;

import java.util.Optional;
import cn.freshchef.auth.api.AccountStateCommand;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.AuditQuery;
import cn.freshchef.common.api.AuditView;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.Page;

/**
 * sysadmin 模块对外服务（详细设计第 4 章）。其他模块只能依赖本接口与 api 包内的 DTO。
 */
public interface SystemAdminService {

    /** 验证 SYSTEM_ADMIN 和不少于 5 字原因后委托 auth 修改账号。 */
    void changeAccount(Actor admin, AccountStateCommand cmd);

    /** 经 auth 只读查询账号凭证与风控字段，附锁定数与封禁数（API-SYS-01）。 */
    AccountPage listAccounts(Actor admin, AccountQuery query);

    /** 校验参数白名单、取值范围及临期阈值大小关系；MySQL 更新与审计同事务，提交后刷新 Redis。 */
    ConfigSnapshot updateConfig(Actor admin, ConfigCommand cmd);

    /** 复用参数批量变更与审计流程，原子恢复基线默认值。 */
    void resetConfig(Actor admin);

    /** 校验基本单位、默认分区、保质期、日耗速与品类；保鲜常识由 recipe 维护。 */
    FoodDictItemView saveDictionary(Actor admin, DictionaryCommand cmd);

    /** 按名称、类型与品类分页（API-SYS-06）。 */
    Page<DictionaryView> listDictionary(Actor admin, DictionaryQuery query);

    /** 逻辑删除并写审计；已引用的库存与配料保留原名称（API-SYS-09）。 */
    void deleteDictionary(Actor admin, Long dictId);

    /** 公开给 inventory/preentry/shopping 查询，未命中返回空而非猜测食品类别。 */
    Optional<DictionaryView> match(String rawName);

    /** 通过 common 的只读审计服务分页查询并脱敏。 */
    Page<AuditView> queryAudit(Actor admin, AuditQuery query);
}
