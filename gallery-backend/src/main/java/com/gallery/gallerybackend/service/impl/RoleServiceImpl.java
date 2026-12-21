package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.cache.UserAuthorityCache;
import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.PermissionVO;
import com.gallery.gallerybackend.dto.RoleRequest;
import com.gallery.gallerybackend.dto.RoleVO;
import com.gallery.gallerybackend.entity.Permission;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.mapper.PermissionMapper;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.RolePermissionMapper;
import com.gallery.gallerybackend.service.RoleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色管理实现：角色的增删改查、权限矩阵维护
 */
@Service
public class RoleServiceImpl implements RoleService {

    private final RoleMapper roleMapper;

    private final PermissionMapper permissionMapper;

    private final RolePermissionMapper rolePermissionMapper;

    private final UserAuthorityCache userAuthorityCache;

    public RoleServiceImpl(RoleMapper roleMapper, PermissionMapper permissionMapper,
                           RolePermissionMapper rolePermissionMapper, UserAuthorityCache userAuthorityCache) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.userAuthorityCache = userAuthorityCache;
    }

    @Override
    public List<RoleVO> list() {
        List<Role> roles = roleMapper.selectAll();
        List<RoleVO> list = new ArrayList<>();
        for (Role role : roles) {
            list.add(toVO(role));
        }
        return list;
    }

    @Override
    public RoleVO detail(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        return toVO(role);
    }

    @Override
    @Transactional
    public Long create(RoleRequest request) {
        if (roleMapper.selectByCode(request.getCode()) != null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "角色编码已存在");
        }
        Role role = new Role();
        role.setCode(request.getCode());
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        roleMapper.insert(role);
        return role.getId();
    }

    private static final String ROLE_BLOGGER = "blogger";

    @Override
    @Transactional
    public void update(Long id, RoleRequest request) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        if (ROLE_BLOGGER.equals(role.getCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "博主角色固定拥有全部权限，不能修改");
        }
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        roleMapper.update(role);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        if (ROLE_BLOGGER.equals(role.getCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "博主角色固定拥有全部权限，不能删除");
        }
        if (roleMapper.countUserByRoleId(id) > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该角色下还有用户，无法删除");
        }
        rolePermissionMapper.deleteByRoleId(id);
        roleMapper.deleteById(id);
        // 角色被删，所有用户的授权快照都可能失效
        evictAllAfterCommit();
    }

    @Override
    @Transactional
    public void assignPermissions(Long id, List<String> permissionCodes) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        if (ROLE_BLOGGER.equals(role.getCode())) {
            // 博主是站点主人，始终固定拥有全部权限（包括以后新增的权限），不允许收窄或修改
            throw new BusinessException(ResultCode.FORBIDDEN, "博主角色固定拥有全部权限，不能修改");
        }
        List<Permission> permissions = new ArrayList<>();
        for (String code : permissionCodes == null ? List.<String>of() : permissionCodes) {
            Permission permission = permissionMapper.selectByCode(code);
            if (permission == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "权限不存在：" + code);
            }
            permissions.add(permission);
        }
        rolePermissionMapper.deleteByRoleId(id);
        for (Permission permission : permissions) {
            rolePermissionMapper.insert(id, permission.getId());
        }
        // 权限矩阵变更后立刻失效缓存，事务提交后再清一次，避免并发请求在提交前重新写入旧权限
        evictAllAfterCommit();
    }

    /**
     * 清理全站授权缓存；若当前处于事务中，提交后再补清一次，消除提交窗口内的旧快照
     */
    private void evictAllAfterCommit() {
        userAuthorityCache.evictAll();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    userAuthorityCache.evictAll();
                }
            });
        }
    }

    @Override
    public List<PermissionVO> permissionCatalog() {
        List<Permission> permissions = permissionMapper.selectAll();
        List<PermissionVO> list = new ArrayList<>();
        for (Permission permission : permissions) {
            list.add(new PermissionVO(permission.getCode(), permission.getName(), permission.getModule()));
        }
        return list;
    }

    private RoleVO toVO(Role role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setCode(role.getCode());
        vo.setName(role.getName());
        vo.setDescription(role.getDescription());
        vo.setPermissionCodes(permissionMapper.selectCodesByRoleId(role.getId()));
        vo.setUserCount(roleMapper.countUserByRoleId(role.getId()));
        return vo;
    }
}
