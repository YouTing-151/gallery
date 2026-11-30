package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.AddressRequest;
import com.gallery.gallerybackend.dto.AddressVO;

import java.util.List;

/**
 * 收货地址业务接口（数据归属校验：只能操作自己的地址）
 */
public interface AddressService {

    List<AddressVO> listMine();

    Long create(AddressRequest request);

    void update(Long id, AddressRequest request);

    void delete(Long id);

    void setDefault(Long id);
}