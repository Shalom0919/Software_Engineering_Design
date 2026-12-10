package cn.freshchef.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ErrorCodeTest {

    @Test
    void has37BusinessCodesWithUniqueNumbers() {
        assertThat(ErrorCode.values()).hasSize(37);
        assertThat(Arrays.stream(ErrorCode.values()).map(ErrorCode::getCode).collect(Collectors.toSet()))
                .hasSize(37);
    }

    @Test
    void codesMatchSpecification() {
        assertThat(ErrorCode.SESSION_EXPIRED.getCode()).isEqualTo(20001);
        assertThat(ErrorCode.SESSION_EXPIRED.getHttpStatus()).isEqualTo(401);
        assertThat(ErrorCode.SYSTEM_ERROR.getCode()).isEqualTo(10500);
        assertThat(ErrorCode.SYSTEM_ERROR.getHttpStatus()).isEqualTo(500);
        assertThat(ErrorCode.AI_QUOTA_EXHAUSTED.getHttpStatus()).isEqualTo(429);
    }
}
