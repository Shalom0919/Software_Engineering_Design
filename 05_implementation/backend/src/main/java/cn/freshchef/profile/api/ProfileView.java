package cn.freshchef.profile.api;

import java.time.LocalTime;
import java.util.List;

/** 偏好快照（API-PROF-01、02）；不含账号凭据。 */
public record ProfileView(String nickname, Integer householdSize, List<String> allergies, LocalTime reminderTime) {
}
