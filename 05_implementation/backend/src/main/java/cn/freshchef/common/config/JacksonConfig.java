package cn.freshchef.common.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JSON 约定（概要设计 3.1.1）：金额、数量、比率（BigDecimal）以字符串输出；
 * 时间点输出为带 +08:00 的 ISO 8601；提醒时刻输出为 HH:mm；主键 Long 仍为 JSON 数字。
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer freshchefJacksonCustomizer() {
        return builder -> builder
                .serializerByType(BigDecimal.class, new StdSerializer<BigDecimal>(BigDecimal.class) {
                    @Override
                    public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider provider)
                            throws IOException {
                        gen.writeString(value.toPlainString());
                    }
                })
                .serializerByType(LocalDateTime.class, new StdSerializer<LocalDateTime>(LocalDateTime.class) {
                    @Override
                    public void serialize(LocalDateTime value, JsonGenerator gen, SerializerProvider provider)
                            throws IOException {
                        gen.writeString(value.atOffset(ZoneOffset.ofHours(8))
                                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
                    }
                })
                .serializerByType(LocalTime.class, new StdSerializer<LocalTime>(LocalTime.class) {
                    @Override
                    public void serialize(LocalTime value, JsonGenerator gen, SerializerProvider provider)
                            throws IOException {
                        gen.writeString(value.format(HH_MM));
                    }
                });
    }
}
