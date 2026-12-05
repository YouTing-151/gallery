package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.config.LoginPolicyProperties;
import com.gallery.gallerybackend.service.impl.InMemoryLoginAttemptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 登录失败锁定策略单元测试：计数、锁定、解锁、成功清零
 */
class InMemoryLoginAttemptServiceTest {

    private MutableClock clock;

    private InMemoryLoginAttemptService service;

    @BeforeEach
    void setUp() {
        LoginPolicyProperties properties = new LoginPolicyProperties();
        properties.setFailLimit(5);
        properties.setLockMinutes(15);
        clock = new MutableClock(Instant.parse("2026-12-05T08:00:00Z"));
        service = new InMemoryLoginAttemptService(properties, clock);
    }

    @Test
    @DisplayName("未失败时剩余次数等于上限")
    void freshAccountHasFullQuota() {
        assertEquals(5, service.remainingAttempts("user01"));
        assertFalse(service.isLocked("user01"));
        assertEquals(0, service.lockRemainSeconds("user01"));
    }

    @Test
    @DisplayName("连续失败 5 次后锁定 15 分钟")
    void lockAfterFiveFailures() {
        for (int i = 1; i <= 4; i++) {
            assertEquals(i, service.recordFailure("user01"));
            assertFalse(service.isLocked("user01"));
        }
        assertEquals(5, service.recordFailure("user01"));

        assertTrue(service.isLocked("user01"));
        assertEquals(0, service.remainingAttempts("user01"));
        assertEquals(Duration.ofMinutes(15).getSeconds(), service.lockRemainSeconds("user01"));
    }

    @Test
    @DisplayName("锁定期内继续失败不会延长锁定，也不会重置计数")
    void failureDuringLockKeepsLock() {
        for (int i = 0; i < 5; i++) {
            service.recordFailure("user01");
        }
        clock.advance(Duration.ofMinutes(5));

        assertEquals(5, service.recordFailure("user01"));
        assertEquals(Duration.ofMinutes(10).getSeconds(), service.lockRemainSeconds("user01"));
    }

    @Test
    @DisplayName("锁定期满自动解锁，失败计数归零重新开始")
    void unlockAfterLockPeriod() {
        for (int i = 0; i < 5; i++) {
            service.recordFailure("user01");
        }
        clock.advance(Duration.ofMinutes(15));

        assertFalse(service.isLocked("user01"));
        assertEquals(5, service.remainingAttempts("user01"));
        assertEquals(1, service.recordFailure("user01"));
        assertFalse(service.isLocked("user01"));
    }

    @Test
    @DisplayName("登录成功后清零，账号可继续使用完整次数")
    void clearOnSuccess() {
        service.recordFailure("user01");
        service.recordFailure("user01");
        service.clear("user01");

        assertEquals(5, service.remainingAttempts("user01"));
        assertEquals(1, service.recordFailure("user01"));
    }

    @Test
    @DisplayName("账号前后空格视为同一账号，避免绕过计数")
    void blankTrimmedToSameKey() {
        service.recordFailure("user01");
        assertEquals(2, service.recordFailure(" user01 "));
    }

    /**
     * 可控时钟：按需推进时间，稳定测试锁定与解锁
     */
    private static final class MutableClock extends Clock {

        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        private void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
