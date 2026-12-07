package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.config.CaptchaProperties;
import com.gallery.gallerybackend.dto.CaptchaVO;
import com.gallery.gallerybackend.service.CaptchaService;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 内存版图形验证码：算式题 + 干扰线，一次性消费；单机部署够用
 */
@Service
public class InMemoryCaptchaService implements CaptchaService {

    private static final int WIDTH = 132;

    private static final int HEIGHT = 44;

    private static final String DATA_URI_PREFIX = "data:image/png;base64,";

    /** 验证码编号 -> 答案与过期时间 */
    private final Map<String, CaptchaEntry> entries = new ConcurrentHashMap<>();

    private final CaptchaProperties properties;

    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public InMemoryCaptchaService(CaptchaProperties properties) {
        this(properties, Clock.systemDefaultZone());
    }

    /**
     * 便于单元测试注入可控时钟
     */
    public InMemoryCaptchaService(CaptchaProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public CaptchaVO generate() {
        purgeExpired();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int left = random.nextInt(2, 10);
        int right = random.nextInt(1, 10);
        boolean plus = random.nextBoolean();
        if (!plus && left <= right) {
            // 减法保证结果非负，避免用户输入负号
            int temp = left;
            left = right + 1;
            right = temp;
        }
        int answer = plus ? left + right : left - right;
        String text = left + (plus ? " + " : " - ") + right + " = ?";

        String captchaId = UUID.randomUUID().toString().replace("-", "");
        entries.put(captchaId, new CaptchaEntry(String.valueOf(answer),
                clock.instant().plus(Duration.ofSeconds(properties.getExpireSeconds()))));

        return new CaptchaVO(captchaId, renderImage(text), properties.getExpireSeconds());
    }

    @Override
    public boolean verify(String captchaId, String code) {
        if (captchaId == null || code == null) {
            return false;
        }
        // 一次性消费：先移除再比对，同一编号无法重复使用
        CaptchaEntry entry = entries.remove(captchaId.trim());
        if (entry == null || !entry.expireAt().isAfter(clock.instant())) {
            return false;
        }
        return entry.answer().equals(code.trim());
    }

    /**
     * 仅测试使用：取出某张验证码的正确答案
     */
    String answerOf(String captchaId) {
        CaptchaEntry entry = entries.get(captchaId);
        return entry == null ? null : entry.answer();
    }

    /**
     * 清理过期验证码，防止内存无限增长
     */
    private void purgeExpired() {
        Instant now = clock.instant();
        Iterator<Map.Entry<String, CaptchaEntry>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            if (!iterator.next().getValue().expireAt().isAfter(now)) {
                iterator.remove();
            }
        }
    }

    /**
     * 用 JDK 自带 2D 绘制算式图片，免引入第三方验证码库
     */
    private String renderImage(String text) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(245, 247, 250));
            graphics.fillRect(0, 0, WIDTH, HEIGHT);

            // 干扰线：数量与位置随机，颜色偏浅不遮挡文字
            ThreadLocalRandom random = ThreadLocalRandom.current();
            graphics.setStroke(new BasicStroke(1.2f));
            for (int i = 0; i < 6; i++) {
                graphics.setColor(new Color(random.nextInt(120, 200), random.nextInt(120, 200), random.nextInt(120, 200)));
                graphics.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                        random.nextInt(WIDTH), random.nextInt(HEIGHT));
            }

            // 文字：字号与基线小幅抖动，增加机器识别难度
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
            graphics.setColor(new Color(40, 70, 120));
            graphics.drawString(text, 10, 32 + random.nextInt(4));

            // 噪点
            for (int i = 0; i < 40; i++) {
                graphics.setColor(new Color(random.nextInt(80, 180), random.nextInt(80, 180), random.nextInt(80, 180)));
                graphics.fillRect(random.nextInt(WIDTH), random.nextInt(HEIGHT), 1, 1);
            }
        } finally {
            graphics.dispose();
        }

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return DATA_URI_PREFIX + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("验证码图片生成失败", e);
        }
    }

    /**
     * 验证码条目：答案 + 到期时间
     */
    private record CaptchaEntry(String answer, Instant expireAt) {
    }
}
