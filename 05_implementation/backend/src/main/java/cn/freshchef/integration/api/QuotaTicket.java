package cn.freshchef.integration.api;

import lombok.Getter;
import lombok.Setter;

/**
 * 额度预占凭据。allowed 为 false 表示当日额度已用完，调用方按自己的业务码返回
 * （AI 配菜 42001、小票识别 31003）；used 为当日已用次数，供响应展示剩余额度。
 */
@Getter
@Setter
public class QuotaTicket {

    private Long userId;
    private String requestId;
    private String redisKey;
    private boolean allowed;
    private long used;
    private long limit;
}
