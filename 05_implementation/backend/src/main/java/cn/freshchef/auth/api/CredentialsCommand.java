package cn.freshchef.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class CredentialsCommand {

    /** 微信建号用户首次补设账密时填写；已有用户名时不可改。 */
    private String username;

    /** 已有密码时必须带原密码。 */
    private String oldPassword;

    @NotBlank
    @Size(min = 8, max = 20)
    private String newPassword;
}
