package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.config.LoginPolicyProperties;
import com.gallery.gallerybackend.service.LoginAttemptService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存版登录失败计数：单机部署够用，重启清零；集群版后续用 Redis 替换（A4）
 */
@Service
public class InMemoryLoginAttemptService implements LoginAttemptService {

    /** 账号 -> 失败计数与锁定到期时间 */
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    private final LoginPolicyProperties properties;

    private final Clock clock;

    public InMemoryLoginAttemptService(LoginPolicyProperties properties) {
        this(properties, Clock.systemDefaultZone());
    }

    /**
     * 便于单元测试注入可控时钟
     */
    public InMemoryLoginAttemptService(LoginPolicyProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public boolean isLocked(String account) {
        Attempt attempt = attempts.get(key(account));
        return attempt != null && attempt.lockUntil() != null && attempt.lockUntil().isAfter(clock.instant());
    }

    @Override
    public long lockRemainSeconds(String account) {
        Attempt attempt = attempts.get(key(account));
        if (attempt == null || attempt.lockUntil() == null) {
            return 0;
        }
        long remain = Duration.between(clock.instant(), attempt.lockUntil()).getSeconds();
        return Math.max(0, remain);
    }

    @Override
    public int recordFailure(String account) {
        Attempt updated = attempts.compute(key(account), (key, old) -> {
            Instant now = clock.instant();
            int failures = old == null ? 0 : old.failures();
            // 锁定期内继续失败没有意义，保持原状态；锁定期已过则重新计数
            if (old != null && old.lockUntil() != null) {
                if (old.lockUntil().isAfter(now)) {
                    return old;
                }
                failures = 0;
            }
            int next = failures + 1;
            if (next >= properties.getFailLimit()) {
                return new Attempt(next, now.plus(Duration.ofMinutes(properties.getLockMinutes())));
            }
            return new Attempt(next, null);
        });
        return updated.failures();
    }

    @Override
    public void clear(String account) {
        attempts.remove(key(account));
    }

    @Override
    public int remainingAttempts(String account) {
        Attempt attempt = current(account);
        if (attempt.lockUntil() != null) {
            return 0;
        }
        return Math.max(0, properties.getFailLimit() - attempt.failures());
    }

    @Override
    public int failLimit() {
        return properties.getFailLimit();
    }

    /**
     * 读取有效状态：锁定已过期的记录按未失败处理
     */
    private Attempt current(String account) {
        Attempt attempt = attempts.get(key(account));
        if (attempt == null || attempt.lockUntil() == null) {
            return attempt == null ? Attempt.EMPTY : attempt;
        }
        if (!attempt.lockUntil().isAfter(clock.instant())) {
            return Attempt.EMPTY;
        }
        return attempt;
    }

    private String key(String account) {
        return account == null ? "" : account.trim();
    }

    /**
     * 不可变计数快照，避免并发下读到半更新状态
     */
    private record Attempt(int failures, Instant lockUntil) {
        private static final Attempt EMPTY = new Attempt(0, null);
    }
}
