package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.cache.UserAuthorityCache;
import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.RoleRequest;
import com.gallery.gallerybackend.dto.RoleVO;
import com.gallery.gallerybackend.entity.Permission;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.mapper.PermissionMapper;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.RolePermissionMapper;
import com.gallery.gallerybackend.service.impl.RoleServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 角色与权限管理单元测试
 */
@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private PermissionMapper permissionMapper;

    @Mock
    private RolePermissionMapper rolePermissionMapper;

    @Mock
    private UserAuthorityCache userAuthorityCache;

    @InjectMocks
    private RoleServiceImpl roleService;

    private Role role(String code) {
        Role role = new Role();
        role.setId(2L);
        role.setCode(code);
        role.setName("管理员");
        role.setDescription("站点管理员");
        return role;
    }

    @Test
    @DisplayName("角色列表带权限编码与绑定用户数")
    void listReturnsPermissionCodes() {
        when(roleMapper.selectAll()).thenReturn(List.of(role("admin")));
        when(permissionMapper.selectCodesByRoleId(2L)).thenReturn(List.of("user:list", "notice:create"));
        when(roleMapper.countUserByRoleId(2L)).thenReturn(1);

        List<RoleVO> list = roleService.list();

        assertEquals(1, list.size());
        assertEquals(2, list.get(0).getPermissionCodes().size());
        assertEquals(1, list.get(0).getUserCount());
    }

    @Test
    @DisplayName("新增角色：编码重复被拒绝")
    void createDuplicateCodeShouldFail() {
        RoleRequest request = new RoleRequest();
        request.setCode("admin");
        request.setName("管理员2");
        when(roleMapper.selectByCode("admin")).thenReturn(role("admin"));

        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.create(request));
        assertEquals(400, ex.getCode());
        verify(roleMapper, never()).insert(any());
    }

    @Test
    @DisplayName("新增角色成功")
    void createSuccess() {
        RoleRequest request = new RoleRequest();
        request.setCode("editor");
        request.setName("编辑");
        when(roleMapper.selectByCode("editor")).thenReturn(null);
        when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
            Role r = invocation.getArgument(0);
            r.setId(9L);
            return 1;
        });

        Long id = roleService.create(request);
        assertEquals(9L, id);
    }

    @Test
    @DisplayName("删除角色：角色下仍有用户时拒绝")
    void deleteRoleWithUsersShouldFail() {
        when(roleMapper.selectById(2L)).thenReturn(role("admin"));
        when(roleMapper.countUserByRoleId(2L)).thenReturn(3);

        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.delete(2L));
        assertEquals("该角色下还有用户，无法删除", ex.getMessage());
        verify(roleMapper, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("给角色分配权限：先清空再逐条写入")
    void assignPermissionsSuccess() {
        when(roleMapper.selectById(2L)).thenReturn(role("admin"));
        Permission p1 = new Permission();
        p1.setId(3L);
        p1.setCode("user:list");
        Permission p2 = new Permission();
        p2.setId(47L);
        p2.setCode("notice:create");
        when(permissionMapper.selectByCode("user:list")).thenReturn(p1);
        when(permissionMapper.selectByCode("notice:create")).thenReturn(p2);

        roleService.assignPermissions(2L, List.of("user:list", "notice:create"));

        verify(rolePermissionMapper).deleteByRoleId(2L);
        verify(rolePermissionMapper, times(2)).insert(eq(2L), anyLong());
    }

    @Test
    @DisplayName("给角色分配权限：非法权限编码被拒绝")
    void assignInvalidPermissionShouldFail() {
        when(roleMapper.selectById(2L)).thenReturn(role("admin"));
        when(permissionMapper.selectByCode("unknown:code")).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> roleService.assignPermissions(2L, List.of("unknown:code")));
        verify(rolePermissionMapper, never()).deleteByRoleId(anyLong());
    }
}
