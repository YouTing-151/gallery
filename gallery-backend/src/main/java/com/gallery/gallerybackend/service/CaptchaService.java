package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.CaptchaVO;

/**
 * 图形验证码：生成算式图片，一次性校验
 */
public interface CaptchaService {

    /**
     * 生成一张验证码（答案只存在服务端）
     */
    CaptchaVO generate();

    /**
     * 校验验证码，无论成功与否都作废，防止同一张图反复试探
     */
    boolean verify(String captchaId, String code);
}
