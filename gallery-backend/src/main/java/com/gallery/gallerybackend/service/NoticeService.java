package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.NoticeQuery;
import com.gallery.gallerybackend.dto.NoticeRequest;
import com.gallery.gallerybackend.dto.NoticeVO;
import com.gallery.gallerybackend.dto.PageResult;

/**
 * 站点通知业务接口
 */
public interface NoticeService {

    PageResult<NoticeVO> page(NoticeQuery query);

    Long create(NoticeRequest request);

    void delete(Long id);
}