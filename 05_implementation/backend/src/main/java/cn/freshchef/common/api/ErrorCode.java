package cn.freshchef.common.api;

/**
 * 业务码（详细设计 5.5，共 40 个）。码段：10xxx 通用；11xxx 文件；2xxxx auth/profile/sysadmin；
 * 30xxx 库存；31xxx 预录入；40xxx 菜谱；41xxx 采购；42xxx AI；5xxxx 月报与社区；60xxx 通知；9xxxx 外部依赖。
 * HTTP 状态码只表示大类，前端以 code 与 message 展示（概要设计 7.1）。
 */
public enum ErrorCode {
    PARAM_INVALID(10001, 400, "参数校验失败"),
    NOT_FOUND(10002, 404, "资源不存在或不属于当前用户"),
    IDEMPOTENCY_CONFLICT(10003, 409, "同一幂等键的请求内容不一致"),
    SYSTEM_ERROR(10500, 500, "系统开小差，请稍后重试（附 traceId）"),
    IMAGE_INVALID(11001, 400, "图片格式、大小或张数不符"),
    SESSION_EXPIRED(20001, 401, "登录状态已失效，请重新登录"),
    BAD_CREDENTIALS(20002, 401, "用户名或密码错误（提示剩余次数）"),
    ACCOUNT_LOCKED(20003, 403, "账号已临时锁定（提示解锁时间）"),
    ACCOUNT_BANNED(20004, 403, "账号已被封禁"),
    WECHAT_ALREADY_BOUND(20005, 409, "该微信已绑定其他账号"),
    USERNAME_TAKEN(20006, 409, "用户名已被占用"),
    PASSWORD_REQUIRED_BEFORE_UNBIND(20007, 400, "请先设置登录密码再解绑微信"),
    OLD_PASSWORD_WRONG(20008, 400, "原密码错误"),
    ENTRY_ROLE_MISMATCH(20009, 403, "入口与账号角色不符"),
    FORBIDDEN(22001, 403, "无权限，或不能封禁当前登录账号"),
    CONFIG_OUT_OF_RANGE(22002, 400, "参数取值越界或阈值关系不成立"),
    DICT_NAME_EXISTS(22003, 409, "字典标准名称已存在"),
    FOOD_NOT_EDITABLE(30001, 409, "食材已用完或已丢弃，不能再修改"),
    QUANTITY_EXCEEDS_REMAINING(30002, 409, "用量超过当前余量"),
    UNIT_NOT_CONVERTIBLE(30003, 400, "单位不同，无法自动换算"),
    LOG_NOT_REVOCABLE(30004, 409, "该记录已不可撤销"),
    REVIEW_REQUIRED(31001, 400, "请先逐条核对标黄条目并勾选已核对总额"),
    BATCH_MODIFIED(31002, 409, "批次已被修改，请刷新"),
    RECEIPT_QUOTA_EXHAUSTED(31003, 429, "今日识别次数已用完"),
    BATCH_CONFIRMED(31004, 409, "批次已确认，不能再修改"),
    BARCODE_NOT_FOUND(31005, 404, "条码未收录，请手动录入"),
    RECIPE_NOT_FOUND(40001, 404, "菜谱不存在或未发布"),
    STOCK_CHANGED(40002, 409, "库存已变化，请重新预览"),
    RECIPE_VERSION_CONFLICT(40003, 409, "菜谱已被其他管理员修改"),
    SHOPPING_CONFLICT(41001, 409, "清单已在其他端更新，请核对"),
    SHOPPING_TRANSFER_INVALID(41002, 409, "所选项未购买或已在待确认批次中"),
    AI_QUOTA_EXHAUSTED(42001, 429, "今日 AI 配菜次数已用完"),
    ADVICE_EXPIRED(51001, 409, "建议已过适用月份"),
    AUDIT_VERSION_CONFLICT(52001, 409, "该内容已被其他管理员处理，请刷新"),
    ALREADY_REPORTED(52002, 409, "已举报过该菜谱"),
    WECHAT_NOT_BOUND(60001, 400, "未绑定微信，无法订阅提醒"),
    WECHAT_UNAVAILABLE(90001, 503, "微信服务暂不可用"),
    BILL_SERVICE_UNAVAILABLE(91001, 503, "条码或账单服务暂不可用，请手动录入"),
    RECOGNITION_UNAVAILABLE(92001, 503, "识别服务暂不可用，请改用手动或账单导入"),
    STORAGE_UNAVAILABLE(93001, 503, "图片存储暂不可用，请稍后重试");

    private final int code;
    private final int httpStatus;
    private final String message;

    ErrorCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
