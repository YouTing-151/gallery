package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Address;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收货地址 Mapper
 */
@Mapper
public interface AddressMapper {

    List<Address> selectByUserId(@Param("userId") Long userId);

    Address selectById(@Param("id") Long id);

    int insert(Address address);

    int update(Address address);

    int deleteById(@Param("id") Long id);

    /** 取消该用户的全部默认地址 */
    int clearDefault(@Param("userId") Long userId);

    int setDefault(@Param("id") Long id);
}