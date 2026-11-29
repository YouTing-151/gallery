package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.util.List;

/**
 * 给角色分配权限（全量覆盖，可传空列表表示清空）
 */
@Data
public class RolePermissionAssignRequest {

    private List<String> permissionCodes;
}
