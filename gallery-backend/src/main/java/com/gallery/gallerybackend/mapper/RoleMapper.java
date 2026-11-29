package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Role;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RoleMapper {

    /** 全部角色 */
    List<Role> selectAll();

    Role selectById(Long id);

    Role selectByCode(String code);

    /** 某用户拥有的角色编码 */
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    /** 某用户拥有的角色 */
    List<Role> selectByUserId(@Param("userId") Long userId);

    int insert(Role role);

    int update(Role role);

    int deleteById(Long id);

    /** 统计绑定了该角色的用户数，删除角色前校验 */
    int countUserByRoleId(@Param("roleId") Long roleId);
}
