package com.gallery.gallerybackend.dto;

/**
 * 图形验证码：只下发编号与图片，答案保存在服务端
 */
public class CaptchaVO {

    /** 验证码编号，登录/注册时原样带回 */
    private String captchaId;

    /** PNG 图片的 base64 Data URI，前端可直接放进 img.src */
    private String image;

    /** 有效期（秒），前端可据此提示刷新 */
    private int expireSeconds;

    public CaptchaVO() {
    }

    public CaptchaVO(String captchaId, String image, int expireSeconds) {
        this.captchaId = captchaId;
        this.image = image;
        this.expireSeconds = expireSeconds;
    }

    public String getCaptchaId() {
        return captchaId;
    }

    public void setCaptchaId(String captchaId) {
        this.captchaId = captchaId;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public int getExpireSeconds() {
        return expireSeconds;
    }

    public void setExpireSeconds(int expireSeconds) {
        this.expireSeconds = expireSeconds;
    }
}
