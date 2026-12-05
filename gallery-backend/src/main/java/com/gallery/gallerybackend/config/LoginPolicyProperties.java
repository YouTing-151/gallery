package com.gallery.gallerybackend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 登录安全策略配置：连续失败上限与锁定时长
 */
@Component
@ConfigurationProperties(prefix = "gallery.login")
public class LoginPolicyProperties {

    /** 连续失败达到该次数即锁定账号，默认 5 次 */
    private int failLimit = 5;

    /** 锁定持续时长（分钟），默认 15 分钟 */
    private int lockMinutes = 15;

    public int getFailLimit() {
        return failLimit;
    }

    public void setFailLimit(int failLimit) {
        this.failLimit = failLimit;
    }

    public int getLockMinutes() {
        return lockMinutes;
    }

    public void setLockMinutes(int lockMinutes) {
        this.lockMinutes = lockMinutes;
    }
}
