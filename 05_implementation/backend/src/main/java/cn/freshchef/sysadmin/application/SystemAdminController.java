package cn.freshchef.sysadmin.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.sysadmin.api.SystemAdminService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * SystemAdminController：承接 API-SYS-01～10（SYSTEM_ADMIN 专用）。
 * 只做身份提取、参数校验与响应包装，业务在 SystemAdminService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class SystemAdminController {

    private final SystemAdminService service;

    public SystemAdminController(SystemAdminService service) {
        this.service = service;
    }

    /**
     * API-SYS-01 账号列表（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @GetMapping("/api/v1/admin/sysadmin/accounts")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> listAccounts() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-01 账号列表");
    }

    /**
     * API-SYS-02 封禁或解封账号（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PutMapping("/api/v1/admin/sysadmin/accounts/{userId}/status")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> changeAccountStatus(@PathVariable Long userId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-02 封禁或解封账号");
    }

    /**
     * API-SYS-03 查询系统参数（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @GetMapping("/api/v1/admin/sysadmin/configs")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> listConfigs() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-03 查询系统参数");
    }

    /**
     * API-SYS-04 修改系统参数（系统管理员 · I1～I2 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PutMapping("/api/v1/admin/sysadmin/configs")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> updateConfigs() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-04 修改系统参数");
    }

    /**
     * API-SYS-05 恢复默认参数（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/admin/sysadmin/configs/reset")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> resetConfigs() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-05 恢复默认参数");
    }

    /**
     * API-SYS-06 字典项列表（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @GetMapping("/api/v1/admin/sysadmin/dict-items")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> listDictItems() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-06 字典项列表");
    }

    /**
     * API-SYS-07 新增字典项（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PostMapping("/api/v1/admin/sysadmin/dict-items")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> createDictItem() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-07 新增字典项");
    }

    /**
     * API-SYS-08 修改字典项（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @PutMapping("/api/v1/admin/sysadmin/dict-items/{dictId}")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> updateDictItem(@PathVariable Long dictId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-08 修改字典项");
    }

    /**
     * API-SYS-09 删除字典项（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @DeleteMapping("/api/v1/admin/sysadmin/dict-items/{dictId}")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> deleteDictItem(@PathVariable Long dictId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-09 删除字典项");
    }

    /**
     * API-SYS-10 审计日志查询（系统管理员 · I1 · UC-03）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.3 节对应接口。
     */
    @GetMapping("/api/v1/admin/sysadmin/audit-logs")
    @RequireRoles({Role.SYSTEM_ADMIN})
    public ApiResponse<Object> queryAuditLogs() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-SYS-10 审计日志查询");
    }
}
