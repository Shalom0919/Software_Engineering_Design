package cn.freshchef.inventory.api;

import java.math.BigDecimal;
import cn.freshchef.common.domain.Unit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class ConsumeCommand {

    /** 操作幂等键，绑定请求摘要，禁止换载荷重放。 */
    @NotBlank
    @Size(max = 64)
    private String operationId;

    private BigDecimal quantity;
    private Unit unit;

    /** true 表示全部用完。 */
    private Boolean useAll;
}
