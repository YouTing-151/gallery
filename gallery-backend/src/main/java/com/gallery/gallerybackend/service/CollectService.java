package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.WorkVO;

import java.util.List;

/**
 * 收藏业务接口
 */
public interface CollectService {

    /** 收藏：重复收藏幂等，计数只加一次 */
    void collect(Long workId);

    /** 取消收藏：未收藏时幂等返回，计数不会变成负数 */
    void uncollect(Long workId);

    /** 当前用户收藏的作品，按收藏时间倒序 */
    List<WorkVO> myCollected();
}
