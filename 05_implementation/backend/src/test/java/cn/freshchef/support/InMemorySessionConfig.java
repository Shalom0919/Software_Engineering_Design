package cn.freshchef.support;

import cn.freshchef.auth.infrastructure.SessionStore;
import cn.freshchef.common.domain.Role;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/** 测试不依赖 Redis：用内存实现替换会话读写（仓库约定）。 */
@Configuration
public class InMemorySessionConfig {

    @Bean
    @Primary
    public SessionStore inMemorySessionStore() {
        return new SessionStore(null, Duration.ofDays(7)) {
            private final Map<String, Session> sessions = new ConcurrentHashMap<>();

            @Override
            public String create(Long userId, Role role) {
                String token = UUID.randomUUID().toString();
                sessions.put(token, new Session(userId, role));
                return token;
            }

            @Override
            public Session find(String token) {
                return sessions.get(token);
            }

            @Override
            public void delete(String token) {
                sessions.remove(token);
            }

            @Override
            public void deleteAll(Long userId) {
                sessions.values().removeIf(s -> s.userId().equals(userId));
            }
        };
    }
}
