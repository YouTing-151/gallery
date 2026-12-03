package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.WorkQuery;
import com.gallery.gallerybackend.dto.WorkRequest;
import com.gallery.gallerybackend.dto.WorkVO;

/**
 * 作品业务接口
 */
public interface WorkService {

    PageResult<WorkVO> page(WorkQuery query);

    /** 详情，附带当前用户的点赞 / 收藏状态 */
    WorkVO detail(Long id);

    Long create(WorkRequest request);

    void update(Long id, WorkRequest request);

    void delete(Long id);
}
