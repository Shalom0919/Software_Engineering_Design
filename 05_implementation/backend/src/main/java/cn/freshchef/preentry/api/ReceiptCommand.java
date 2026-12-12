package cn.freshchef.preentry.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 小票识别建批命令（API-PRE-02，Iteration 2）：与 AI 配菜共用每日额度。 */
@Getter
@Setter
public class ReceiptCommand {

    /** 幂等键。 */
    @NotBlank
    @Size(max = 64)
    private String requestId;

    /** API-FILE-01 返回的对象键，用途为 RECEIPT。 */
    @NotBlank
    @Size(max = 255)
    private String imageKey;
}
