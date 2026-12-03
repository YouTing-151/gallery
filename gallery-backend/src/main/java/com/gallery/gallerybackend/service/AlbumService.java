package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.CollectionRequest;
import com.gallery.gallerybackend.dto.CollectionVO;

import java.util.List;

/**
 * 合集业务接口：无限嵌套、树形返回
 */
public interface AlbumService {

    /** 返回树形合集列表（含 children），按 sort、id 升序 */
    List<CollectionVO> tree();

    /** 返回扁平列表（不带 children） */
    List<CollectionVO> list();

    Long create(CollectionRequest request);

    void update(Long id, CollectionRequest request);

    void delete(Long id);
}
