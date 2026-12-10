package cn.freshchef.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class CredentialsCommand {

    /** 8～20 位，同时包含大写字母、小写字母与数字（账号创建与改密时校验）。 */
    public static final String STRONG_PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,20}$";

    /** 微信建号用户首次补设账密时填写；已有用户名时不可改。 */
    @Pattern(regexp = "^[A-Za-z0-9_]{4,16}$")
    private String username;

    /** 已有密码时必须带原密码。 */
    private String oldPassword;

    @NotBlank
    @Pattern(regexp = STRONG_PASSWORD, message = "须 8～20 位且同时包含大写字母、小写字母与数字")
    private String newPassword;
}
