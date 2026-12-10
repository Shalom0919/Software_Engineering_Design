package cn.freshchef.profile.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 修改个人偏好（API-PROF-02）。 */
@Getter
@Setter
public class ProfileCommand {

    @NotBlank
    @Size(min = 2, max = 12)
    private String nickname;

    @NotNull
    @Min(1)
    @Max(10)
    private Integer householdSize;

    /** 每项 1～10 字，至多 20 项。 */
    @Size(max = 20)
    private List<@NotBlank @Size(max = 10) String> allergies;

    /** HH:mm。 */
    @NotNull
    @JsonFormat(pattern = "HH:mm")
    private LocalTime reminderTime;
}
