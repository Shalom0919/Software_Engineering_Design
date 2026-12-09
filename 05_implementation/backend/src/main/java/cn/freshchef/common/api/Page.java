package cn.freshchef.common.api;

import java.util.List;

/** 分页结果：{@code list} 为当前页元素，{@code total} 为总条数。 */
public record Page<T>(List<T> list, long total) {

    public static <T> Page<T> of(List<T> list, long total) {
        return new Page<>(list, total);
    }

    public static <T> Page<T> empty() {
        return new Page<>(List.of(), 0);
    }
}
