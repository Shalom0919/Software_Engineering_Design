package cn.freshchef.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.domain.Role;
import cn.freshchef.profile.api.ProfileService;
import cn.freshchef.profile.api.ReminderTarget;
import cn.freshchef.support.WebTestBase;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** API-PROF-01～03 与提醒候选查询。 */
class ProfileApiTest extends WebTestBase {

    @Autowired
    private ProfileService profileService;

    @Test
    void getAndUpdateProfile() throws Exception {
        String token = registerUser(uniqueName("prof"));
        mvc.perform(get("/api/v1/profile").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.householdSize").value(2))
                .andExpect(jsonPath("$.data.reminderTime").value("09:00"))
                .andExpect(jsonPath("$.data.allergies").isArray());
        mvc.perform(put("/api/v1/profile").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nickname", "小厨", "householdSize", 3,
                                "allergies", List.of("花生", "虾"), "reminderTime", "20:30"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("小厨"))
                .andExpect(jsonPath("$.data.householdSize").value(3))
                .andExpect(jsonPath("$.data.allergies[1]").value("虾"))
                .andExpect(jsonPath("$.data.reminderTime").value("20:30"));
    }

    @Test
    void updateProfileValidatesFields() throws Exception {
        String token = registerUser(uniqueName("profbad"));
        mvc.perform(put("/api/v1/profile").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nickname", "小", "householdSize", 11,
                                "reminderTime", "20:30"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(put("/api/v1/profile").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nickname", "小厨", "householdSize", 2,
                                "reminderTime", "25:00"))))
                .andExpect(jsonPath("$.code").value(10001));
    }

    @Test
    void profileRequiresUserLogin() throws Exception {
        mvc.perform(get("/api/v1/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/profile").header("Authorization", bearer(adminToken(Role.CONTENT_ADMIN))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));
        mvc.perform(patch("/api/v1/profile/household-size").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"householdSize\":3}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changeHouseholdSize() throws Exception {
        String token = registerUser(uniqueName("house"));
        mvc.perform(patch("/api/v1/profile/household-size").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"householdSize\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.householdSize").value(5));
        mvc.perform(get("/api/v1/profile").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.householdSize").value(5));
        mvc.perform(patch("/api/v1/profile/household-size").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"householdSize\":0}"))
                .andExpect(jsonPath("$.code").value(10001));
    }

    @Test
    void miniProgramUsesTheSameHouseholdPatch() throws Exception {
        String url = "/api/v1/profile/household-size?_method=PATCH";
        String token = registerUser(uniqueName("wxhouse"));
        postJson(url, Map.of("householdSize", 6), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.householdSize").value(6));
        postJson(url, Map.of("householdSize", 11), token).andExpect(jsonPath("$.code").value(10001));
        postJson(url, Map.of("householdSize", 3), null).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/profile").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.householdSize").value(6));
    }

    @Test
    void findDueReturnsUsersWhoseReminderTimeHasPassed() throws Exception {
        registerUser(uniqueName("due"));
        List<ReminderTarget> due = profileService.findDue(LocalDate.now(), LocalTime.of(9, 0), null).list();
        assertThat(due).isNotEmpty().allMatch(t -> !t.reminderTime().isAfter(LocalTime.of(9, 0)));
        Long last = due.get(due.size() - 1).userId();
        assertThat(profileService.findDue(LocalDate.now(), LocalTime.of(9, 0), last).list())
                .allMatch(t -> t.userId() > last);
        assertThat(profileService.findDue(LocalDate.now(), LocalTime.of(8, 59), null).list())
                .allMatch(t -> t.reminderTime().isBefore(LocalTime.of(9, 0)));
    }
}
