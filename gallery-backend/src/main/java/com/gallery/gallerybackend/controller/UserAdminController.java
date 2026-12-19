package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.common.audit.Audit;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.ResetPasswordRequest;
import com.gallery.gallerybackend.dto.UserCreateRequest;
import com.gallery.gallerybackend.dto.UserQuery;
import com.gallery.gallerybackend.dto.UserRoleAssignRequest;
import com.gallery.gallerybackend.dto.UserUpdateRequest;
import com.gallery.gallerybackend.dto.UserVO;
import com.gallery.gallerybackend.service.UserAdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口（后端强制权限校验，绕过前端直接调接口同样被拦截）
 */
@RestController
@RequestMapping("/api/admin/users")
public class UserAdminController {

    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('user:list')")
    public Result<PageResult<UserVO>> page(UserQuery query) {
        return Result.success(userAdminService.page(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('user:list')")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.success(userAdminService.detail(id));
    }

    @PostMapping
    @PreAuthorize("@perm.has('user:create')")
    @Audit(module = "用户管理", action = "新增用户")
    public Result<Long> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.success(userAdminService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('user:update')")
    @Audit(module = "用户管理", action = "修改用户")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        userAdminService.update(id, request);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("@perm.has('user:status')")
    @Audit(module = "用户管理", action = "启用/禁用用户")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userAdminService.updateStatus(id, status);
        return Result.success();
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("@perm.has('user:assign-role')")
    @Audit(module = "用户管理", action = "分配角色")
    public Result<Void> assignRoles(@PathVariable Long id, @Valid @RequestBody UserRoleAssignRequest request) {
        userAdminService.assignRoles(id, request.getRoleCodes());
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('user:delete')")
    @Audit(module = "用户管理", action = "删除用户")
    public Result<Void> delete(@PathVariable Long id) {
        userAdminService.delete(id);
        return Result.success();
    }

    /** 重置登录密码：博主可重置管理员/客服/访客，管理员只能重置访客 */
    @PutMapping("/{id}/password")
    @PreAuthorize("@perm.has('user:update')")
    @Audit(module = "用户管理", action = "重置密码")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        userAdminService.resetPassword(id, request.getPassword());
        return Result.success();
    }
}

