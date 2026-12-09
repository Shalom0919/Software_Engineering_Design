package cn.freshchef.community.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.community.api.CommunityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AdminCommunityController：承接 API-COMM-07～10（CONTENT_ADMIN 专用）。
 * 只做身份提取、参数校验与响应包装，业务在 CommunityService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class AdminCommunityController {

    private final CommunityService service;

    public AdminCommunityController(CommunityService service) {
        this.service = service;
    }

    /**
     * API-COMM-07 待审投稿列表（内容管理员 · I2 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/admin/community/posts")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> listPendingPosts() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-07 待审投稿列表");
    }

    /**
     * API-COMM-08 审核投稿（内容管理员 · I2 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @PutMapping("/api/v1/admin/community/posts/{recipeId}/audit")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> auditPost(@PathVariable Long recipeId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-08 审核投稿");
    }

    /**
     * API-COMM-09 举报工单列表（内容管理员 · I2 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/admin/community/tickets")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> listTickets() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-09 举报工单列表");
    }

    /**
     * API-COMM-10 处理举报（内容管理员 · I2 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @PutMapping("/api/v1/admin/community/tickets/{ticketId}")
    @RequireRoles({Role.CONTENT_ADMIN})
    public ApiResponse<Object> handleTicket(@PathVariable Long ticketId) {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-10 处理举报");
    }
}
