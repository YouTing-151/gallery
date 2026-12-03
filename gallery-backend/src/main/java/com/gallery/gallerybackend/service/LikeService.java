package com.gallery.gallerybackend.service;

/**
 * 点赞业务接口
 */
public interface LikeService {

    /** 点赞：重复点赞幂等，计数只加一次 */
    void like(Long workId);

    /** 取消点赞：未点赞时幂等返回，计数不会变成负数 */
    void unlike(Long workId);
}
