package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.PermissionVO;
import com.gallery.gallerybackend.dto.RolePermissionAssignRequest;
import com.gallery.gallerybackend.dto.RoleRequest;
import com.gallery.gallerybackend.dto.RoleVO;
import com.gallery.gallerybackend.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色与权限管理接口
 */
@RestController
@RequestMapping("/api/admin/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('role:list')")
    public Result<List<RoleVO>> list() {
        return Result.success(roleService.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('role:list')")
    public Result<RoleVO> detail(@PathVariable Long id) {
        return Result.success(roleService.detail(id));
    }

    @GetMapping("/permissions")
    @PreAuthorize("@perm.has('role:list')")
    public Result<List<PermissionVO>> permissions() {
        return Result.success(roleService.permissionCatalog());
    }

    @PostMapping
    @PreAuthorize("@perm.has('role:create')")
    public Result<Long> create(@Valid @RequestBody RoleRequest request) {
        return Result.success(roleService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('role:update')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        roleService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('role:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("@perm.has('role:assign-perm')")
    public Result<Void> assignPermissions(@PathVariable Long id,
                                         @RequestBody RolePermissionAssignRequest request) {
        roleService.assignPermissions(id, request.getPermissionCodes());
        return Result.success();
    }
}
