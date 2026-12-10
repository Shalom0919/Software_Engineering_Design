package cn.freshchef.auth.api;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 输入命令（字段与校验见详细设计 5.3 关键命令与返回对象；完整字段见概要设计 3.1 节对应接口）。
 */
@Getter
@Setter
public class LoginCommand {

    /** 4～16 位字母、数字或下划线。 */
    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_]{4,16}$")
    private String username;

    /** 8～20 位，不写日志。 */
    @NotBlank
    @Size(min = 8, max = 20)
    private String password;

    /** 由控制器按入口设置（API-AUTH-09 为 true），不从请求体读取：小程序入口只签发 USER，工作台入口只签发管理员。 */
    @JsonIgnore
    private boolean adminEntry;
}
