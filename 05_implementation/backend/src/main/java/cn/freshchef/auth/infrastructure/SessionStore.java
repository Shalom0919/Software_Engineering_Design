package cn.freshchef.auth.infrastructure;

import cn.freshchef.common.domain.Role;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 会话（详细设计 6.1）：{@code session:<令牌>} 存 "userId:role"，有效期取应用配置、不滑动续期；
 * {@code user-sessions:<userId>} 记该用户全部令牌，封禁或改密时整体删除。
 */
@Component
public class SessionStore {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redis;
    private final Duration ttl;

    public SessionStore(StringRedisTemplate redis, @Value("${freshchef.session-ttl:7d}") Duration ttl) {
        this.redis = redis;
        this.ttl = ttl;
    }

    public record Session(Long userId, Role role) {
    }

    /** 签发 256 位随机令牌。 */
    public String create(Long userId, Role role) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.opsForValue().set(sessionKey(token), userId + ":" + role.name(), ttl);
        redis.opsForSet().add(userKey(userId), token);
        redis.expire(userKey(userId), ttl);
        return token;
    }

    /** 查不到返回 null。 */
    public Session find(String token) {
        String value = redis.opsForValue().get(sessionKey(token));
        if (value == null) {
            return null;
        }
        int sep = value.indexOf(':');
        return new Session(Long.valueOf(value.substring(0, sep)), Role.valueOf(value.substring(sep + 1)));
    }

    public void delete(String token) {
        Session session = find(token);
        redis.delete(sessionKey(token));
        if (session != null) {
            redis.opsForSet().remove(userKey(session.userId()), token);
        }
    }

    public void deleteAll(Long userId) {
        Set<String> tokens = redis.opsForSet().members(userKey(userId));
        if (tokens != null) {
            tokens.forEach(t -> redis.delete(sessionKey(t)));
        }
        redis.delete(userKey(userId));
    }

    private static String sessionKey(String token) {
        return "session:" + token;
    }

    private static String userKey(Long userId) {
        return "user-sessions:" + userId;
    }
}
