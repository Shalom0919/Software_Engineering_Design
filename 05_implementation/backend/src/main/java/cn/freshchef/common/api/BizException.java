package cn.freshchef.common.api;

/**
 * 业务异常：携带业务码与可公开的提示语；堆栈只写服务日志，不返回客户端。
 */
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /** 使用自定义提示语（如“剩余 3 次”“请于 15:30 后重试”），业务码与 HTTP 状态不变。 */
    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
