package cn.freshchef.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 封禁或解封账号（API-SYS-02）；userId 取自路径。 */
@Getter
@Setter
public class AccountStateCommand {

    private Long userId;

    /** BAN 封禁 / UNBAN 解封。 */
    @NotBlank
    @Pattern(regexp = "BAN|UNBAN")
    private String action;

    /** 处理原因，不少于 5 字。 */
    @NotBlank
    @Size(min = 5, max = 200)
    private String reason;
}
