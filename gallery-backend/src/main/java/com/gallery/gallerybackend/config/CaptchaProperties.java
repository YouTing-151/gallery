package com.gallery.gallerybackend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 图形验证码配置
 */
@Component
@ConfigurationProperties(prefix = "gallery.captcha")
public class CaptchaProperties {

    /** 是否强制校验验证码，单元测试可关闭 */
    private boolean enabled = true;

    /** 验证码有效期（秒） */
    private int expireSeconds = 120;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getExpireSeconds() {
        return expireSeconds;
    }

    public void setExpireSeconds(int expireSeconds) {
        this.expireSeconds = expireSeconds;
    }
}
