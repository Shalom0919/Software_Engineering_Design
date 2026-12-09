package cn.freshchef;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 用概要设计的 {@code sql/schema.sql}（去掉 MySQL 专有选项后）在 H2 内存库建表，再让 24 个 Mapper 各执行一次
 * 带全部实体字段的查询：实体字段与表列对不上（改了一边没改另一边）会在这里立刻失败。
 * 同时验证整个应用上下文（控制器、过滤器、服务骨架、事件发布器）能够启动。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:freshchef;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
class MapperSmokeTest {

    private static final Path SCHEMA = Path.of("..", "..", "03_high_level_design_specification", "sql", "schema.sql");

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Map<String, BaseMapper<?>> mappers;

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void all24MappersMatchTheSchema() throws IOException {
        runSchema();
        assertThat(mappers).hasSize(24);
        mappers.forEach((name, mapper) -> {
            try {
                QueryWrapper wrapper = new QueryWrapper();
                wrapper.last("LIMIT 1");
                ((BaseMapper) mapper).selectList(wrapper);
            } catch (Exception e) {
                throw new AssertionError(name + " 与 schema.sql 不一致：" + rootMessage(e), e);
            }
        });
    }

    private void runSchema() throws IOException {
        String sql = Files.readString(SCHEMA, StandardCharsets.UTF_8);
        sql = sql.substring(0, sql.indexOf("初始化数据"));
        sql = sql.replaceAll("(?m)^--.*$", "");
        sql = Pattern.compile("CREATE DATABASE.*?;", Pattern.DOTALL).matcher(sql).replaceAll("");
        sql = sql.replaceAll("(?m)^\\s*USE\\s+`\\w+`;", "").replaceAll("(?m)^\\s*SET\\s+[^;]*;", "");
        sql = sql.replaceAll("\\)\\s*ENGINE=[^;]*;", ");");
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        for (String stmt : sql.split(";")) {
            if (!stmt.isBlank()) {
                jdbc.execute(stmt);
            }
        }
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t.getMessage();
    }
}
