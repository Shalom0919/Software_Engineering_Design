package cn.freshchef.sysadmin.application;

import cn.freshchef.auth.api.AccountStateCommand;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.AuditQuery;
import cn.freshchef.common.api.AuditView;
import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.domain.AccountStatus;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.ActorContext;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.sysadmin.api.AccountPage;
import cn.freshchef.sysadmin.api.AccountQuery;
import cn.freshchef.sysadmin.api.ConfigCommand;
import cn.freshchef.sysadmin.api.DictionaryCommand;
import cn.freshchef.sysadmin.api.DictionaryQuery;
import cn.freshchef.sysadmin.api.DictionaryView;
import cn.freshchef.sysadmin.api.FoodDictItemView;
import cn.freshchef.sysadmin.api.SystemAdminService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * SystemAdminController：承接 API-SYS-01～10（SYSTEM_ADMIN 专用）。
 * 只做身份提取、参数校验与响应包装，业务在 SystemAdminService 中完成（详细设计 5.1、5.2）。
 */
@RestController
@RequireRoles({Role.SYSTEM_ADMIN})
public class SystemAdminController {

    private final SystemAdminService service;
    private final ConfigReader configReader;

    public SystemAdminController(SystemAdminService service, ConfigReader configReader) {
        this.service = service;
        this.configReader = configReader;
    }

    /** API-SYS-01 账号列表。 */
    @GetMapping("/api/v1/admin/sysadmin/accounts")
    public ApiResponse<AccountPage> listAccounts(@Valid AccountQuery query) {
        return ApiResponse.ok(service.listAccounts(ActorContext.require(), query));
    }

    /** API-SYS-02 封禁或解封账号。 */
    @PutMapping("/api/v1/admin/sysadmin/accounts/{userId}/status")
    public ApiResponse<Map<String, Object>> changeAccountStatus(@PathVariable Long userId,
                                                               @Valid @RequestBody AccountStateCommand cmd) {
        cmd.setUserId(userId);
        service.changeAccount(ActorContext.require(), cmd);
        AccountStatus status = "BAN".equals(cmd.getAction()) ? AccountStatus.BANNED : AccountStatus.NORMAL;
        return ApiResponse.ok(Map.of("userId", userId, "accountStatus", status));
    }

    /** API-SYS-03 查询系统参数：读 MySQL 中的生效值。 */
    @GetMapping("/api/v1/admin/sysadmin/configs")
    public ApiResponse<ConfigSnapshot> listConfigs() {
        return ApiResponse.ok(configReader.readConfig());
    }

    /** API-SYS-04 修改系统参数。 */
    @PutMapping("/api/v1/admin/sysadmin/configs")
    public ApiResponse<ConfigSnapshot> updateConfigs(@Valid @RequestBody ConfigCommand cmd) {
        return ApiResponse.ok(service.updateConfig(ActorContext.require(), cmd));
    }

    /** API-SYS-05 恢复默认参数。 */
    @PostMapping("/api/v1/admin/sysadmin/configs/reset")
    public ApiResponse<ConfigSnapshot> resetConfigs() {
        service.resetConfig(ActorContext.require());
        return ApiResponse.ok(configReader.readConfig());
    }

    /** API-SYS-06 字典项列表。 */
    @GetMapping("/api/v1/admin/sysadmin/dict-items")
    public ApiResponse<Page<DictionaryView>> listDictItems(@Valid DictionaryQuery query) {
        return ApiResponse.ok(service.listDictionary(ActorContext.require(), query));
    }

    /** API-SYS-07 新增字典项。 */
    @PostMapping("/api/v1/admin/sysadmin/dict-items")
    public ApiResponse<FoodDictItemView> createDictItem(@Valid @RequestBody DictionaryCommand cmd) {
        cmd.setDictId(null);
        return ApiResponse.ok(service.saveDictionary(ActorContext.require(), cmd));
    }

    /** API-SYS-08 修改字典项。 */
    @PutMapping("/api/v1/admin/sysadmin/dict-items/{dictId}")
    public ApiResponse<FoodDictItemView> updateDictItem(@PathVariable Long dictId,
                                                        @Valid @RequestBody DictionaryCommand cmd) {
        cmd.setDictId(dictId);
        return ApiResponse.ok(service.saveDictionary(ActorContext.require(), cmd));
    }

    /** API-SYS-09 删除字典项（逻辑删除）。 */
    @DeleteMapping("/api/v1/admin/sysadmin/dict-items/{dictId}")
    public ApiResponse<Void> deleteDictItem(@PathVariable Long dictId) {
        service.deleteDictionary(ActorContext.require(), dictId);
        return ApiResponse.ok();
    }

    /** API-SYS-10 审计日志查询（只读）。 */
    @GetMapping("/api/v1/admin/sysadmin/audit-logs")
    public ApiResponse<Page<AuditView>> queryAuditLogs(@Valid AuditQuery query) {
        return ApiResponse.ok(service.queryAudit(ActorContext.require(), query));
    }
}
