package cn.freshchef.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 注册命令（API-AUTH-03）。 */
@Getter
@Setter
public class RegisterCommand {

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_]{4,16}$")
    private String username;

    /** 8～20 位，同时包含大写字母、小写字母与数字。 */
    @NotBlank
    @Pattern(regexp = CredentialsCommand.STRONG_PASSWORD, message = "须 8～20 位且同时包含大写字母、小写字母与数字")
    private String password;

    /** 2～12 字，缺省取登录名。 */
    @Size(min = 2, max = 12)
    private String nickname;
}
