package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.config.CaptchaProperties;
import com.gallery.gallerybackend.dto.CaptchaVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 图形验证码单元测试：生成、校验、一次性、过期
 */
class InMemoryCaptchaServiceTest {

    private MutableClock clock;

    private InMemoryCaptchaService captchaService;

    @BeforeEach
    void setUp() {
        CaptchaProperties properties = new CaptchaProperties();
        properties.setExpireSeconds(120);
        clock = new MutableClock(Instant.parse("2026-12-05T08:00:00Z"));
        captchaService = new InMemoryCaptchaService(properties, clock);
    }

    @Test
    @DisplayName("生成验证码：返回编号、PNG data URI 与有效期")
    void generateReturnsImage() {
        CaptchaVO captcha = captchaService.generate();

        assertNotNull(captcha.getCaptchaId());
        assertEquals(32, captcha.getCaptchaId().length());
        assertTrue(captcha.getImage().startsWith("data:image/png;base64,"));
        assertEquals(120, captcha.getExpireSeconds());
        assertNotNull(captchaService.answerOf(captcha.getCaptchaId()));
    }

    @Test
    @DisplayName("答案正确时校验通过")
    void verifyCorrectAnswer() {
        CaptchaVO captcha = captchaService.generate();
        String answer = captchaService.answerOf(captcha.getCaptchaId());

        assertTrue(captchaService.verify(captcha.getCaptchaId(), answer));
    }

    @Test
    @DisplayName("答案错误时校验失败")
    void verifyWrongAnswer() {
        CaptchaVO captcha = captchaService.generate();

        assertFalse(captchaService.verify(captcha.getCaptchaId(), "999"));
    }

    @Test
    @DisplayName("一张验证码只能用一次，答对后立即作废")
    void verifyIsOneTime() {
        CaptchaVO captcha = captchaService.generate();
        String answer = captchaService.answerOf(captcha.getCaptchaId());

        assertTrue(captchaService.verify(captcha.getCaptchaId(), answer));
        assertFalse(captchaService.verify(captcha.getCaptchaId(), answer));
        assertNull(captchaService.answerOf(captcha.getCaptchaId()));
    }

    @Test
    @DisplayName("答错也作废，防止反复猜同一张图")
    void wrongAnswerAlsoConsumes() {
        CaptchaVO captcha = captchaService.generate();
        String answer = captchaService.answerOf(captcha.getCaptchaId());

        assertFalse(captchaService.verify(captcha.getCaptchaId(), "000"));
        assertFalse(captchaService.verify(captcha.getCaptchaId(), answer));
    }

    @Test
    @DisplayName("超过有效期后校验失败")
    void expiredCaptchaFails() {
        CaptchaVO captcha = captchaService.generate();
        String answer = captchaService.answerOf(captcha.getCaptchaId());
        clock.advance(Duration.ofSeconds(121));

        assertFalse(captchaService.verify(captcha.getCaptchaId(), answer));
    }

    @Test
    @DisplayName("空编号或空答案直接判失败，不抛异常")
    void blankInputFails() {
        assertFalse(captchaService.verify(null, "1"));
        assertFalse(captchaService.verify("not-exists", "1"));
        CaptchaVO captcha = captchaService.generate();
        assertFalse(captchaService.verify(captcha.getCaptchaId(), null));
    }

    @Test
    @DisplayName("答案始终为非负整数，减法不会出现负数")
    void answerNeverNegative() {
        for (int i = 0; i < 200; i++) {
            CaptchaVO captcha = captchaService.generate();
            int answer = Integer.parseInt(captchaService.answerOf(captcha.getCaptchaId()));
            assertTrue(answer >= 0);
        }
    }

    /**
     * 可控时钟：用于验证过期逻辑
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
