package cn.freshchef.ledger.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.ledger.api.LedgerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * LedgerController：承接 API-LEDG-01～02（只读）。
 * 只做身份提取、参数校验与响应包装，业务在 LedgerService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class LedgerController {

    private final LedgerService service;

    public LedgerController(LedgerService service) {
        this.service = service;
    }

    /**
     * API-LEDG-01 按日消费汇总（用户 · I1 · UC-10）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/ledger/daily")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> daily() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-LEDG-01 按日消费汇总");
    }

    /**
     * API-LEDG-02 账单明细（用户 · I1 · UC-10）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/ledger/expenses")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listExpenses() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-LEDG-02 账单明细");
    }
}
