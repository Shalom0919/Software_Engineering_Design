package cn.freshchef.common.api;

import org.slf4j.MDC;

/**
 * 统一响应：{@code code}（0 为成功）、{@code message}、{@code data}、{@code traceId}。
 * HTTP 状态码只表示大类，业务码以 {@link ErrorCode} 为准（详细设计 5.1、5.5）。
 */
public record ApiResponse<T>(int code, String message, T data, String traceId) {

    public static final String TRACE_KEY = "traceId";

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "OK", data, MDC.get(TRACE_KEY));
    }

    public static ApiResponse<Void> ok() {
        return ok(null);
    }

    public static ApiResponse<Void> fail(int code, String message) {
        return new ApiResponse<>(code, message, null, MDC.get(TRACE_KEY));
    }

    public static ApiResponse<Void> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getMessage());
    }
}
