package cn.freshchef.shopping.api;

import java.util.List;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class CheckedSyncCommand {

    /** 离线期间的勾选变更，单次最多 200 条，只同步布尔勾选。 */
    @NotNull
    @Size(max = 200)
    private List<CheckedChange> changes;

    @Getter
    @Setter
    public static class CheckedChange {
        private Long itemId;
        private Long baseRevision;
        private Boolean checked;
    }
}
