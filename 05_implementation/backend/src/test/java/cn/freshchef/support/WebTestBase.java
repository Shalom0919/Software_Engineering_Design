package cn.freshchef.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import cn.freshchef.common.domain.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * 接口测试基类：H2 内存库加载概要设计 schema.sql（JSON 列在 H2 中按文本存）、10 个系统参数与 05_implementation/seed.sql，
 * 会话用 {@link InMemorySessionConfig}。各测试用不同的用户名，彼此不清库。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:freshchef_api;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureMockMvc
public abstract class WebTestBase {

    protected static final String PASSWORD = "Fresh2026";

    private static final Path SCHEMA = Path.of("..", "..", "03_high_level_design_specification", "sql", "schema.sql");
    private static final Path SEED = Path.of("..", "seed.sql");
    private static final AtomicInteger SEQ = new AtomicInteger();
    private static boolean initialized;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    @BeforeEach
    void initSchemaOnce() throws IOException {
        synchronized (WebTestBase.class) {
            if (!initialized) {
                runSchema();
                initialized = true;
            }
        }
    }

    /** 每次调用返回一个没用过的登录名。 */
    protected static String uniqueName(String prefix) {
        return prefix + "_" + SEQ.incrementAndGet();
    }

    /** 注册一个普通用户并返回令牌。 */
    protected String registerUser(String username) throws Exception {
        JsonNode data = data(postJson("/api/v1/auth/register",
                Map.of("username", username, "password", PASSWORD), null));
        return data.get("token").asText();
    }

    /** 直接插入一个管理员账号，再经 API-AUTH-09 登录，返回令牌。 */
    protected String adminToken(Role role) throws Exception {
        String username = uniqueName(role == Role.SYSTEM_ADMIN ? "sys" : "content");
        insertAccount(username, role);
        return data(postJson("/api/v1/admin/auth/login", Map.of("username", username, "password", PASSWORD), null))
                .get("token").asText();
    }

    protected long insertAccount(String username, Role role) {
        jdbc.update("INSERT INTO user_account (username, password_hash, role, account_status, failed_count) "
                + "VALUES (?, ?, ?, 'NORMAL', 0)", username, new BCryptPasswordEncoder().encode(PASSWORD), role.name());
        return jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?", Long.class, username);
    }

    protected ResultActions postJson(String path, Object body, String token) throws Exception {
        var req = post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(req);
    }

    protected JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).get("data");
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    private void runSchema() throws IOException {
        String all = Files.readString(SCHEMA, StandardCharsets.UTF_8);
        int seed = all.indexOf("初始化数据");
        String sql = all.substring(0, seed);
        sql = sql.replaceAll("(?m)^--.*$", "");
        sql = Pattern.compile("CREATE DATABASE.*?;", Pattern.DOTALL).matcher(sql).replaceAll("");
        sql = sql.replaceAll("(?m)^\\s*USE\\s+`\\w+`;", "").replaceAll("(?m)^\\s*SET\\s+[^;]*;", "");
        sql = sql.replaceAll("\\)\\s*ENGINE=[^;]*;", ");");
        sql = sql.replaceAll("\\bJSON\\b", "VARCHAR(4000)");
        JdbcTemplate jt = new JdbcTemplate(dataSource);
        for (String stmt : sql.split(";")) {
            if (!stmt.isBlank()) {
                jt.execute(stmt);
            }
        }
        String insert = all.substring(all.indexOf("INSERT INTO `system_config`"));
        insert = insert.substring(0, insert.indexOf("ON DUPLICATE KEY UPDATE"));
        jt.execute(insert);
        String seedSql = Files.readString(SEED, StandardCharsets.UTF_8).replaceAll("(?m)^--.*$", "")
                .replaceAll("(?m)^\\s*(USE|SET)\\s+[^;]*;", "");
        for (String stmt : seedSql.split(";")) {
            if (!stmt.isBlank()) {
                jt.execute(stmt);
            }
        }
    }
}
