package cn.freshchef.notify.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 登记订阅授权命令（API-NTF-04）。 */
@Getter
@Setter
public class GrantCommand {

    @NotBlank
    @Size(max = 64)
    private String requestId;

    @NotBlank
    @Size(max = 64)
    private String templateId;

    @NotNull
    private Boolean accepted;
}
