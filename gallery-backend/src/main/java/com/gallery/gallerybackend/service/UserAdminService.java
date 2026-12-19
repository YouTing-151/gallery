package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.UserCreateRequest;
import com.gallery.gallerybackend.dto.UserQuery;
import com.gallery.gallerybackend.dto.UserUpdateRequest;
import com.gallery.gallerybackend.dto.UserVO;

import java.util.List;

/**
 * 用户管理业务（管理员/博主使用）
 */
public interface UserAdminService {

    PageResult<UserVO> page(UserQuery query);

    UserVO detail(Long id);

    Long create(UserCreateRequest request);

    void update(Long id, UserUpdateRequest request);

    void updateStatus(Long id, Integer status);

    void assignRoles(Long id, List<String> roleCodes);

    void resetPassword(Long id, String rawPassword);

    void delete(Long id);
}
