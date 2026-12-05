package com.gallery.gallerybackend.service;

/**
 * 登录失败计数与锁定策略：连续失败达到上限后锁定一段时间
 */
public interface LoginAttemptService {

    /**
     * 账号当前是否处于锁定期
     */
    boolean isLocked(String account);

    /**
     * 锁定剩余秒数，未锁定返回 0
     */
    long lockRemainSeconds(String account);

    /**
     * 记录一次登录失败，返回该账号累计失败次数
     */
    int recordFailure(String account);

    /**
     * 登录成功后清除失败记录
     */
    void clear(String account);

    /**
     * 剩余可尝试次数，锁定时返回 0
     */
    int remainingAttempts(String account);

    /**
     * 失败次数上限
     */
    int failLimit();
}
