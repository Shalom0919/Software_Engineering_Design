package cn.freshchef.preentry.api;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class ConfirmBatchCommand {

    /** 路径参数；批次编号即确认的幂等键。 */
    private Long batchId;

    @NotNull
    private Long contentRevision;

    /** 批次总额告警时必须为 true（已逐条核对）。 */
    private Boolean totalReviewed;
}
