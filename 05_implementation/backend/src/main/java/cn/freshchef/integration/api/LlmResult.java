package cn.freshchef.integration.api;

import lombok.Getter;
import lombok.Setter;

/**
 * 大模型结果：content 为模型返回的 JSON 文本，由调用方按概要设计 5.3 的字段结构校验；
 * 结构非法时 success 为 false，调用方退还额度并降级。
 */
@Getter
@Setter
public class LlmResult {

    private boolean success;
    private String content;
}
