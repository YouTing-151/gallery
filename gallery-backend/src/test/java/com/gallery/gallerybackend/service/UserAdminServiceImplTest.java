package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.cache.UserAuthorityCache;
import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.UserCreateRequest;
import com.gallery.gallerybackend.dto.UserQuery;
import com.gallery.gallerybackend.dto.UserVO;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.UserRoleMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.service.impl.UserAdminServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户管理单元测试：分页、新增、分配角色、删除与自我操作保护
 */
@ExtendWith(MockitoExtension.class)
class UserAdminServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private UserAuthorityCache userAuthorityCache;

    @InjectMocks
    private UserAdminServiceImpl userAdminService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId) {
        LoginUser loginUser = new LoginUser(userId, "admin01", "管理员", "admin",
                List.of("admin"), List.of("user:list"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));
    }

    private User user() {
        User user = new User();
        user.setId(5L);
        user.setAccount("user02");
        user.setNickname("访客2");
        user.setUserCode("U00005");
        user.setRole("user");
        user.setStatus(1);
        return user;
    }

    @Test
    @DisplayName("分页查询：返回总数与角色编码")
    void pageReturnsRoles() {
        UserQuery query = new UserQuery();
        query.setPage(1);
        query.setSize(10);
        when(userMapper.selectPage(null, null, null, 0, 10)).thenReturn(List.of(user()));
        when(userMapper.countPage(null, null, null)).thenReturn(1);
        when(roleMapper.selectRoleCodesByUserId(5L)).thenReturn(List.of("user"));

        PageResult<UserVO> page = userAdminService.page(query);

        assertEquals(1, page.getTotal());
        assertEquals(1, page.getList().size());
        assertEquals(List.of("user"), page.getList().get(0).getRoleCodes());
    }

    @Test
    @DisplayName("分页查询：页码与每页条数有边界保护")
    void pageBoundary() {
        UserQuery query = new UserQuery();
        query.setPage(0);
        query.setSize(500);
        when(userMapper.selectPage(any(), any(), any(), anyInt(), anyInt())).thenReturn(List.of());
        when(userMapper.countPage(any(), any(), any())).thenReturn(0);

        PageResult<UserVO> page = userAdminService.page(query);

        assertEquals(100, page.getSize());
    }

    @Test
    @DisplayName("新增用户：账号重复被拒绝")
    void createDuplicateShouldFail() {
        UserCreateRequest request = new UserCreateRequest();
        request.setAccount("user02");
        request.setPassword("abc123");
        request.setNickname("访客2");
        request.setRoleCodes(List.of("user"));
        when(userMapper.selectByAccount("user02")).thenReturn(user());

        assertThrows(BusinessException.class, () -> userAdminService.create(request));
    }

    @Test
    @DisplayName("新增用户：角色不存在被拒绝")
    void createUnknownRoleShouldFail() {
        UserCreateRequest request = new UserCreateRequest();
        request.setAccount("user03");
        request.setPassword("abc123");
        request.setNickname("访客3");
        request.setRoleCodes(List.of("ghost"));
        when(userMapper.selectByAccount("user03")).thenReturn(null);
        when(roleMapper.selectByCode("ghost")).thenReturn(null);

        assertThrows(BusinessException.class, () -> userAdminService.create(request));
    }

    @Test
    @DisplayName("新增用户成功：写入用户并绑定多个角色")
    void createSuccessWithTwoRoles() {
        UserCreateRequest request = new UserCreateRequest();
        request.setAccount("user04");
        request.setPassword("abc123");
        request.setNickname("访客4");
        request.setRoleCodes(List.of("user", "service"));
        Role r1 = new Role();
        r1.setId(4L);
        r1.setCode("user");
        Role r2 = new Role();
        r2.setId(3L);
        r2.setCode("service");
        when(userMapper.selectByAccount("user04")).thenReturn(null);
        when(roleMapper.selectByCode("user")).thenReturn(r1);
        when(roleMapper.selectByCode("service")).thenReturn(r2);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(8L);
            return 1;
        });

        Long id = userAdminService.create(request);

        assertEquals(8L, id);
        verify(userMapper).updateUserCode(anyLong(), anyString());
        verify(userRoleMapper, times(2)).insert(any());
    }

    @Test
    @DisplayName("禁用/启用：不能操作自己的账号")
    void updateStatusSelfShouldFail() {
        loginAs(2L);
        when(userMapper.selectById(2L)).thenReturn(user());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userAdminService.updateStatus(2L, 0));
        assertEquals(400, ex.getCode());
        verify(userMapper, never()).updateStatus(anyLong(), anyInt());
    }

    @Test
    @DisplayName("删除用户：不能删除自己")
    void deleteSelfShouldFail() {
        loginAs(2L);
        assertThrows(BusinessException.class, () -> userAdminService.delete(2L));
        verify(userMapper, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("分配角色：原有关联先清空再写入")
    void assignRolesReplacesOldRoles() {
        User user = user();
        Role role = new Role();
        role.setId(3L);
        role.setCode("service");
        when(userMapper.selectById(5L)).thenReturn(user);
        when(roleMapper.selectByCode("service")).thenReturn(role);

        userAdminService.assignRoles(5L, List.of("service"));

        verify(userRoleMapper).deleteByUserId(5L);
        verify(userRoleMapper).insert(any());
        verify(userMapper).update(any(User.class));
    }
}
