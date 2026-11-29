package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.UserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserRoleMapper {

    int insert(UserRole userRole);

    int deleteByUserId(@Param("userId") Long userId);

    int deleteByUserIdAndRoleId(@Param("userId") Long userId, @Param("roleId") Long roleId);

    List<UserRole> selectByUserId(@Param("userId") Long userId);
}
