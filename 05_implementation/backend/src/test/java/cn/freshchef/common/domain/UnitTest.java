package cn.freshchef.common.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class UnitTest {

    @Test
    void hasTwelveUnitsIncludingGrain() {
        assertThat(Unit.values()).hasSize(12);
        assertThat(Unit.fromCode("颗")).isEqualTo(Unit.GRAIN);
    }

    @Test
    void jsonUsesCodeValue() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        assertThat(mapper.writeValueAsString(Unit.JIN)).isEqualTo("\"斤\"");
        assertThat(mapper.readValue("\"颗\"", Unit.class)).isEqualTo(Unit.GRAIN);
    }
}
