package cn.freshchef.report.api;

import cn.freshchef.common.domain.AdviceStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 处理减量建议命令（API-RPT-04）：只能改为 APPLIED 或 IGNORED。 */
@Getter
@Setter
public class AdviceCommand {

    @NotNull
    private Long adviceId;

    @NotNull
    private AdviceStatus status;
}
