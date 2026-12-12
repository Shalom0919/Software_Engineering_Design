package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.ConfigReader;
import cn.freshchef.common.api.ConfigSnapshot;
import cn.freshchef.integration.api.QuotaManager;
import cn.freshchef.integration.api.QuotaOutcome;
import cn.freshchef.integration.api.QuotaTicket;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 大模型额度管理（详细设计 6.6）：Redis 键为 quota:llm:日期:userId，调用前 INCR，
 * 超限立即 DECR 并拒绝；失败结算退还 1 次，按东八区自然日过期清零。
 */
@Component
public class QuotaManagerImpl implements QuotaManager {

    private final StringRedisTemplate redis;
    private final ConfigReader configReader;
    private final Clock clock;

    public QuotaManagerImpl(StringRedisTemplate redis, ConfigReader configReader, Clock clock) {
        this.redis = redis;
        this.configReader = configReader;
        this.clock = clock;
    }

    @Override
    public QuotaTicket reserve(Long userId, String requestId) {
        ConfigSnapshot config = configReader.readConfig();
        long limit = config.intValue(ConfigSnapshot.LLM_DAILY_LIMIT);

        QuotaTicket ticket = new QuotaTicket();
        ticket.setUserId(userId);
        ticket.setRequestId(requestId);
        ticket.setLimit(limit);
        if (limit <= 0) {
            ticket.setAllowed(false);
            ticket.setUsed(0);
            return ticket;
        }

        String key = "quota:llm:" + LocalDate.now(clock) + ":" + userId;
        ticket.setRedisKey(key);
        Long used = redis.opsForValue().increment(key);
        if (used != null && used == 1L) {
            LocalDateTime now = LocalDateTime.now(clock);
            LocalDateTime nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay();
            redis.expire(key, Duration.between(now, nextMidnight));
        }
        long current = used == null ? 0 : used;
        if (current > limit) {
            redis.opsForValue().decrement(key);
            ticket.setAllowed(false);
            ticket.setUsed(current - 1);
        } else {
            ticket.setAllowed(true);
            ticket.setUsed(current);
        }
        return ticket;
    }

    @Override
    public void settle(QuotaTicket ticket, QuotaOutcome outcome) {
        if (ticket == null || ticket.getRedisKey() == null || outcome != QuotaOutcome.FAILED) {
            return;
        }
        Long remaining = redis.opsForValue().decrement(ticket.getRedisKey());
        if (remaining != null && remaining < 0) {
            redis.opsForValue().set(ticket.getRedisKey(), "0");
        }
    }
}
