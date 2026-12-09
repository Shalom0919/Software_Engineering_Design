package cn.freshchef.common.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/** 通用分页参数：{@code page} 从 1 起，{@code size} 取 1～100，缺省 20（概要设计 3.1.1）。 */
@Getter
@Setter
public class PageQuery {

    @Min(1)
    private int page = 1;

    @Min(1)
    @Max(100)
    private int size = 20;

    public long offset() {
        return (long) (page - 1) * size;
    }
}
