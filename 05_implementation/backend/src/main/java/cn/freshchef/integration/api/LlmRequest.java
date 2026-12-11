package cn.freshchef.integration.api;

import lombok.Getter;
import lombok.Setter;

/**
 * 大模型请求（Iteration 2）：小票识别传小票图像，AI 配菜传库存与人数上下文。
 * 只传脱敏后的业务内容，不传用户编号、登录名与 OpenID（概要设计 5.3）。
 */
@Getter
@Setter
public class LlmRequest {

    public enum Kind {
        RECEIPT,
        AI_PLAN
    }

    private Kind kind;
    /** 小票识别时为 Base64 内联图像；AI 配菜时为空。 */
    private String imageBase64;
    /** 用户内容：小票识别的品类词表，或 AI 配菜的库存、人数、忌口与最长时长。 */
    private String userContent;
}
