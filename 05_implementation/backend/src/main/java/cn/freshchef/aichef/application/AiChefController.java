package cn.freshchef.aichef.application;

import cn.freshchef.aichef.api.AiChefService;
import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AiChefController：承接 API-AI-01～08（Iteration 2）。
 * 只做身份提取、参数校验与响应包装，业务在 AiChefService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class AiChefController {

    private final AiChefService service;

    public AiChefController(AiChefService service) {
        this.service = service;
    }

    /**
     * API-AI-01 生成或换一批（用户 · I2 · UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/aichef/generate")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> generate() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-01 生成或换一批");
    }

    /**
     * API-AI-02 AI 历史列表（用户 · I2 · UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/aichef/records")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listRecords() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-02 AI 历史列表");
    }

    /**
     * API-AI-03 AI 历史详情（用户 · I2 · UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/aichef/records/{recordId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> getRecord(@PathVariable Long recordId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-03 AI 历史详情");
    }

    /**
     * API-AI-04 提交方案反馈（用户 · I2 · UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PutMapping("/api/v1/aichef/records/{recordId}/feedback")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> submitFeedback(@PathVariable Long recordId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-04 提交方案反馈");
    }

    /**
     * API-AI-05 删除 AI 历史（用户 · I2 · UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @DeleteMapping("/api/v1/aichef/records/{recordId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> deleteRecord(@PathVariable Long recordId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-05 删除 AI 历史");
    }

    /**
     * API-AI-06 按方案扣减预览（用户 · I2 · UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/aichef/records/{recordId}/deduction-preview")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> previewDeduction(@PathVariable Long recordId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-06 按方案扣减预览");
    }

    /**
     * API-AI-07 确认按方案扣减（用户 · I2 · UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @PostMapping("/api/v1/aichef/records/{recordId}/deduction")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> confirmDeduction(@PathVariable Long recordId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-07 确认按方案扣减");
    }

    /**
     * API-AI-08 查询今日额度（用户 · I2 · UC-05、UC-09）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.5 节对应接口。
     */
    @GetMapping("/api/v1/aichef/quota")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> quota() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-AI-08 查询今日额度");
    }
}
