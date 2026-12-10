package cn.freshchef.shopping.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 弱网勾选同步命令（API-SHOP-08）。 */
@Getter
@Setter
public class CheckedSyncCommand {

    /** 离线期间的勾选变更，单次最多 200 条，只同步布尔勾选。 */
    @NotNull
    @Size(max = 200)
    @Valid
    private List<CheckedChange> changes;

    @Getter
    @Setter
    public static class CheckedChange {

        @NotNull
        private Long itemId;

        @NotNull
        private Boolean checked;
    }
}
