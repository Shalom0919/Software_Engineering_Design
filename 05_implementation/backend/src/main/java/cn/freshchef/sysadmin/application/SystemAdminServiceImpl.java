package cn.freshchef.sysadmin.application;

import static cn.freshchef.common.api.ConfigSnapshot.AUDIT_RETENTION_DAYS;
import static cn.freshchef.common.api.ConfigSnapshot.FREEZER_NEAR_DAYS;
import static cn.freshchef.common.api.ConfigSnapshot.FREEZER_URGENT_DAYS;
import static cn.freshchef.common.api.ConfigSnapshot.FRIDGE_NEAR_DAYS;
import static cn.freshchef.common.api.ConfigSnapshot.FRIDGE_URGENT_DAYS;
import static cn.freshchef.common.api.ConfigSnapshot.LLM_DAILY_LIMIT;
import static cn.freshchef.common.api.ConfigSnapshot.LOCK_DURATION_MINUTES;
import static cn.freshchef.common.api.ConfigSnapshot.MAX_LOGIN_ATTEMPTS;
import static cn.freshchef.common.api.ConfigSnapshot.PRE_ENTRY_ARCHIVE_DAYS;
import static cn.freshchef.common.api.ConfigSnapshot.RECEIPT_IMAGE_RETENTION_DAYS;

import cn.freshchef.auth.api.AccountStateCommand;
import cn.freshchef.auth.api.AccountSummary;
import cn.freshchef.auth.api.AuthService;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.AuditCommand;
import cn.freshchef.common.api.AuditQuery;
import cn.freshchef.common.api.AuditView;
import cn.freshchef.common.api.AuditWriter;
import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.sysadmin.api.AccountPage;
import cn.freshchef.sysadmin.api.AccountQuery;
import cn.freshchef.sysadmin.api.ConfigCommand;
import cn.freshchef.sysadmin.api.DictionaryCommand;
import cn.freshchef.sysadmin.api.DictionaryQuery;
import cn.freshchef.sysadmin.api.DictionaryView;
import cn.freshchef.sysadmin.api.FoodDictItemView;
import cn.freshchef.sysadmin.api.SystemAdminService;
import cn.freshchef.sysadmin.domain.FoodDictItem;
import cn.freshchef.sysadmin.domain.SystemConfig;
import cn.freshchef.sysadmin.infrastructure.FoodDictItemMapper;
import cn.freshchef.sysadmin.infrastructure.SystemConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 账号风控、参数热配、食材字典与审计查询（详细设计 4.1.3）。 */
@Service
public class SystemAdminServiceImpl implements SystemAdminService {

    /** 参数取值范围与默认值，与 schema.sql 初始化数据及其 description 一致（概要设计表 sysconfig_keys）。 */
    private record Rule(int min, int max, int defaultValue) {
    }

    private static final Map<String, Rule> RULES = Map.of(
            MAX_LOGIN_ATTEMPTS, new Rule(3, 10, 5),
            LOCK_DURATION_MINUTES, new Rule(5, 120, 15),
            FRIDGE_NEAR_DAYS, new Rule(1, 90, 3),
            FRIDGE_URGENT_DAYS, new Rule(0, 89, 1),
            FREEZER_NEAR_DAYS, new Rule(1, 90, 7),
            FREEZER_URGENT_DAYS, new Rule(0, 89, 3),
            LLM_DAILY_LIMIT, new Rule(0, 100, 10),
            AUDIT_RETENTION_DAYS, new Rule(90, 3650, 90),
            PRE_ENTRY_ARCHIVE_DAYS, new Rule(30, 3650, 180),
            RECEIPT_IMAGE_RETENTION_DAYS, new Rule(7, 365, 30));

    private final AuthService authService;
    private final ConfigReader configReader;
    private final AuditWriter auditWriter;
    private final SystemConfigMapper configMapper;
    private final FoodDictItemMapper dictMapper;

    public SystemAdminServiceImpl(AuthService authService, ConfigReader configReader, AuditWriter auditWriter,
                                  SystemConfigMapper configMapper, FoodDictItemMapper dictMapper) {
        this.authService = authService;
        this.configReader = configReader;
        this.auditWriter = auditWriter;
        this.configMapper = configMapper;
        this.dictMapper = dictMapper;
    }

    @Override
    public void changeAccount(Actor admin, AccountStateCommand cmd) {
        authService.changeAccountState(admin, cmd);
    }

    @Override
    public AccountPage listAccounts(Actor admin, AccountQuery query) {
        Page<AccountSummary> page = authService.listAccounts(query.getKeyword(), query.getRole(),
                query.getAccountStatus(), query);
        PageQuery one = new PageQuery();
        one.setSize(1);
        long locked = authService.listAccounts(null, null, AccountStatus.LOCKED, one).total();
        long banned = authService.listAccounts(null, null, AccountStatus.BANNED, one).total();
        return new AccountPage(page.list(), page.total(), locked, banned);
    }

    @Override
    @Transactional
    public ConfigSnapshot updateConfig(Actor admin, ConfigCommand cmd) {
        Map<String, String> changes = new LinkedHashMap<>();
        cmd.getItems().forEach(i -> changes.put(i.getConfigKey(), i.getConfigValue().trim()));
        return applyConfig(admin, changes, "CONFIG_UPDATE");
    }

    @Override
    @Transactional
    public void resetConfig(Actor admin) {
        Map<String, String> defaults = new LinkedHashMap<>();
        RULES.forEach((k, r) -> defaults.put(k, String.valueOf(r.defaultValue())));
        applyConfig(admin, defaults, "CONFIG_RESET");
    }

    /** 整批校验后更新，与审计同事务；任一项不合法整批拒绝（22002）。 */
    private ConfigSnapshot applyConfig(Actor admin, Map<String, String> changes, String action) {
        Map<String, String> current = new LinkedHashMap<>();
        configReader.readConfig().list().forEach(i -> current.put(i.configKey(), i.configValue()));
        Map<String, String> merged = new LinkedHashMap<>(current);
        changes.forEach((key, value) -> {
            Rule rule = RULES.get(key);
            if (rule == null) {
                throw new BizException(ErrorCode.CONFIG_OUT_OF_RANGE, "未知参数：" + key);
            }
            int v;
            try {
                v = Integer.parseInt(value);
            } catch (NumberFormatException e) {
                throw new BizException(ErrorCode.CONFIG_OUT_OF_RANGE, key + " 须为整数");
            }
            if (v < rule.min() || v > rule.max()) {
                throw new BizException(ErrorCode.CONFIG_OUT_OF_RANGE,
                        key + " 取值范围为 " + rule.min() + "～" + rule.max());
            }
            merged.put(key, String.valueOf(v));
        });
        if (intOf(merged, FRIDGE_URGENT_DAYS) >= intOf(merged, FRIDGE_NEAR_DAYS)
                || intOf(merged, FREEZER_URGENT_DAYS) >= intOf(merged, FREEZER_NEAR_DAYS)) {
            throw new BizException(ErrorCode.CONFIG_OUT_OF_RANGE, "临期阈值须小于接近临期阈值");
        }
        Map<String, String> before = new LinkedHashMap<>();
        Map<String, String> after = new LinkedHashMap<>();
        merged.forEach((key, value) -> {
            if (!value.equals(current.get(key))) {
                before.put(key, current.get(key));
                after.put(key, value);
                configMapper.update(null, new LambdaUpdateWrapper<SystemConfig>()
                        .eq(SystemConfig::getConfigKey, key)
                        .set(SystemConfig::getConfigValue, value));
            }
        });
        auditWriter.appendAudit(new AuditCommand(admin.userId(), action, "config", before, after, true));
        return configReader.readConfig();
    }

    private static int intOf(Map<String, String> values, String key) {
        return Integer.parseInt(values.get(key));
    }

    @Override
    @Transactional
    public FoodDictItemView saveDictionary(Actor admin, DictionaryCommand cmd) {
        boolean food = cmd.getItemType() == ItemType.FOOD;
        if (food == (cmd.getCategory() == Category.HOUSEHOLD)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "品类与物品类型不一致");
        }
        if (food && (cmd.getDefaultZone() == null || cmd.getBaseUnit() == null)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "食材须填写默认分区与基本单位");
        }
        FoodDictItem row = new FoodDictItem();
        row.setStdName(cmd.getStdName().trim());
        row.setItemType(cmd.getItemType());
        row.setCategory(cmd.getCategory());
        row.setDefaultZone(food ? cmd.getDefaultZone() : null);
        row.setFridgeDefaultDays(cmd.getFridgeDefaultDays());
        row.setFreezerDefaultDays(cmd.getFreezerDefaultDays());
        row.setAmbientDefaultDays(cmd.getAmbientDefaultDays());
        row.setBaseUnit(cmd.getBaseUnit());
        row.setDailyRatePerPerson(cmd.getDailyRatePerPerson());
        DictionaryView before = null;
        try {
            if (cmd.getDictId() == null) {
                dictMapper.insert(row);
            } else {
                before = toView(requireDict(cmd.getDictId()));
                row.setDictId(cmd.getDictId());
                dictMapper.update(null, new LambdaUpdateWrapper<FoodDictItem>()
                        .eq(FoodDictItem::getDictId, row.getDictId())
                        .set(FoodDictItem::getStdName, row.getStdName())
                        .set(FoodDictItem::getItemType, row.getItemType())
                        .set(FoodDictItem::getCategory, row.getCategory())
                        .set(FoodDictItem::getDefaultZone, row.getDefaultZone())
                        .set(FoodDictItem::getFridgeDefaultDays, row.getFridgeDefaultDays())
                        .set(FoodDictItem::getFreezerDefaultDays, row.getFreezerDefaultDays())
                        .set(FoodDictItem::getAmbientDefaultDays, row.getAmbientDefaultDays())
                        .set(FoodDictItem::getBaseUnit, row.getBaseUnit())
                        .set(FoodDictItem::getDailyRatePerPerson, row.getDailyRatePerPerson()));
            }
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.DICT_NAME_EXISTS);
        }
        auditWriter.appendAudit(new AuditCommand(admin.userId(), before == null ? "DICT_CREATE" : "DICT_UPDATE",
                "dict:" + row.getDictId(), before, toView(row), true));
        return new FoodDictItemView(row.getDictId());
    }

    @Override
    public Page<DictionaryView> listDictionary(Actor admin, DictionaryQuery query) {
        var page = dictMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<FoodDictItem>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<FoodDictItem>()
                        .like(query.getKeyword() != null && !query.getKeyword().isBlank(),
                                FoodDictItem::getStdName, query.getKeyword())
                        .eq(query.getItemType() != null, FoodDictItem::getItemType, query.getItemType())
                        .eq(query.getCategory() != null, FoodDictItem::getCategory, query.getCategory())
                        .orderByAsc(FoodDictItem::getDictId));
        return Page.of(page.getRecords().stream().map(SystemAdminServiceImpl::toView).toList(), page.getTotal());
    }

    @Override
    @Transactional
    public void deleteDictionary(Actor admin, Long dictId) {
        FoodDictItem row = requireDict(dictId);
        dictMapper.deleteById(dictId);
        auditWriter.appendAudit(new AuditCommand(admin.userId(), "DICT_DELETE", "dict:" + dictId,
                toView(row), null, true));
    }

    @Override
    public Optional<DictionaryView> match(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(dictMapper.selectOne(new LambdaQueryWrapper<FoodDictItem>()
                        .eq(FoodDictItem::getStdName, rawName.trim())))
                .map(SystemAdminServiceImpl::toView);
    }

    @Override
    public Page<AuditView> queryAudit(Actor admin, AuditQuery query) {
        return auditWriter.queryAudit(query);
    }

    private FoodDictItem requireDict(Long dictId) {
        FoodDictItem row = dictMapper.selectById(dictId);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return row;
    }

    private static DictionaryView toView(FoodDictItem r) {
        return new DictionaryView(r.getDictId(), r.getStdName(), r.getItemType(), r.getCategory(), r.getDefaultZone(),
                r.getFridgeDefaultDays(), r.getFreezerDefaultDays(), r.getAmbientDefaultDays(), r.getBaseUnit(),
                r.getDailyRatePerPerson());
    }
}
