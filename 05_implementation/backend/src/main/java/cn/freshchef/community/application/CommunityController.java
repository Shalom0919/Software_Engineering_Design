package cn.freshchef.community.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import cn.freshchef.community.api.CommunityService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CommunityController：承接 API-COMM-01～06（收藏、投稿与举报）。
 * 只做身份提取、参数校验与响应包装，业务在 CommunityService 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class CommunityController {

    private final CommunityService service;

    public CommunityController(CommunityService service) {
        this.service = service;
    }

    /**
     * API-COMM-01 收藏菜谱或 AI 菜品（用户 · I2 · UC-11b）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @PostMapping("/api/v1/community/favorites")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> favorite() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-01 收藏菜谱或 AI 菜品");
    }

    /**
     * API-COMM-02 取消收藏（用户 · I2 · UC-11b）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @DeleteMapping("/api/v1/community/favorites/{favoriteId}")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> unfavorite(@PathVariable Long favoriteId) {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-02 取消收藏");
    }

    /**
     * API-COMM-03 我的收藏列表（用户 · I2 · UC-11b）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/community/favorites")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> listFavorites() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-03 我的收藏列表");
    }

    /**
     * API-COMM-04 提交或重提投稿（用户 · I2 · UC-11b）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @PostMapping("/api/v1/community/posts")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> submitPost() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-04 提交或重提投稿");
    }

    /**
     * API-COMM-05 我的发布（用户 · I2 · UC-11b）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @GetMapping("/api/v1/community/posts/mine")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> myPosts() {
        // TODO：查询参数，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-05 我的发布");
    }

    /**
     * API-COMM-06 举报菜谱（用户 · I2 · UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.6 节对应接口。
     */
    @PostMapping("/api/v1/community/tickets")
    @RequireRoles({Role.USER})
    public ApiResponse<Object> report() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-COMM-06 举报菜谱");
    }
}
