package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.PermissionVO;
import com.gallery.gallerybackend.dto.RoleRequest;
import com.gallery.gallerybackend.dto.RoleVO;

import java.util.List;

/**
 * 角色与权限管理业务
 */
public interface RoleService {

    List<RoleVO> list();

    RoleVO detail(Long id);

    Long create(RoleRequest request);

    void update(Long id, RoleRequest request);

    void delete(Long id);

    /** 给角色重新分配权限（全量覆盖），权限即时生效，无需重启 */
    void assignPermissions(Long id, List<String> permissionCodes);

    /** 权限目录（供管理后台勾选） */
    List<PermissionVO> permissionCatalog();
}
