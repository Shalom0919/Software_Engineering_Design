package cn.freshchef.common.application;

import cn.freshchef.common.api.ApiResponse;
import cn.freshchef.common.api.CommonServices;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.web.RequireRoles;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * FileController：承接 API-FILE-01（multipart 上传）。
 * 只做身份提取、参数校验与响应包装，业务在 CommonServices 中完成（详细设计 5.1、5.2）。
 */
@RestController
public class FileController {

    private final CommonServices service;

    public FileController(CommonServices service) {
        this.service = service;
    }

    /**
     * API-FILE-01 上传图片（用户/内容管理员 · I1 · UC-05、UC-11b、UC-12）。
     * 请求/返回字段、业务规则与错误码见概要设计 3.1.7 节对应接口。
     */
    @PostMapping("/api/v1/common/files")
    @RequireRoles({Role.USER, Role.CONTENT_ADMIN})
    public ApiResponse<Object> upload() {
        // TODO：请求体 @Valid @RequestBody，调用服务并包装 ApiResponse.ok(...)；Actor 用 ActorContext.require() 获取。
        throw new NotImplementedYetException("API-FILE-01 上传图片");
    }
}
