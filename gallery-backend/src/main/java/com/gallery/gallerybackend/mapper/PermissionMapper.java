package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Permission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PermissionMapper {

    /** 权限目录（全量） */
    List<Permission> selectAll();

    /** 某用户拥有的权限编码（经由 user_role -> role_permission 聚合） */
    List<String> selectCodesByUserId(@Param("userId") Long userId);

    /** 某角色拥有的权限编码 */
    List<String> selectCodesByRoleId(@Param("roleId") Long roleId);

    List<Permission> selectByRoleId(@Param("roleId") Long roleId);

    Permission selectByCode(@Param("code") String code);
}
