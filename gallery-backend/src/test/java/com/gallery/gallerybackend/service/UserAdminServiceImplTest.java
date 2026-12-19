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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户管理单元测试：分页、新增、分配角色、删除、自我操作保护、分权范围与重置密码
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

    /** 当前登录者：管理员 */
    private void loginAs(Long userId) {
        LoginUser loginUser = new LoginUser(userId, "admin01", "管理员", "admin",
                List.of("admin"), List.of("user:list"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));
    }

    /** 当前登录者：博主 */
    private void loginAsBlogger(Long userId) {
        LoginUser loginUser = new LoginUser(userId, "blogger01", "听雨", "blogger",
                List.of("blogger"), List.of("user:list"));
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

    private User userWithRole(Long id, String role) {
        User user = user();
        user.setId(id);
        user.setAccount(role + "02");
        user.setRole(role);
        return user;
    }

    @Test
    @DisplayName("分页查询：返回总数与角色编码")
    void pageReturnsRoles() {
        loginAs(2L);
        UserQuery query = new UserQuery();
        query.setPage(1);
        query.setSize(10);
        when(userMapper.selectPage(null, "user", null, 0, 10)).thenReturn(List.of(user()));
        when(userMapper.countPage(null, "user", null)).thenReturn(1);
        when(roleMapper.selectRoleCodesByUserId(5L)).thenReturn(List.of("user"));

        PageResult<UserVO> page = userAdminService.page(query);

        assertEquals(1, page.getTotal());
        assertEquals(1, page.getList().size());
        assertEquals(List.of("user"), page.getList().get(0).getRoleCodes());
    }

    @Test
    @DisplayName("分页查询：管理员筛选管理员角色也只会得到空列表")
    void adminCannotListAdminAccounts() {
        loginAs(2L);
        UserQuery query = new UserQuery();
        query.setRole("admin");

        PageResult<UserVO> page = userAdminService.page(query);

        assertEquals(0, page.getTotal());
        verify(userMapper, never()).selectPage(any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("分页查询：页码与每页条数有边界保护")
    void pageBoundary() {
        loginAs(2L);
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
        loginAs(2L);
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
        loginAs(2L);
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
    @DisplayName("新增用户：博主可以创建多角色账号（访客 + 客服）")
    void createSuccessWithTwoRoles() {
        loginAsBlogger(1L);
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
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertEquals("USER0000001", captor.getValue().getUserCode());
        verify(userMapper, never()).updateUserCode(anyLong(), anyString());
        verify(userRoleMapper, times(2)).insert(any());
    }

    @Test
    @DisplayName("新增用户：管理员不能创建管理员账号（403）")
    void adminCreateAdminForbidden() {
        loginAs(2L);
        UserCreateRequest request = new UserCreateRequest();
        request.setAccount("admin99");
        request.setPassword("abc123");
        request.setNickname("新管理员");
        request.setRoleCodes(List.of("admin"));
        Role adminRole = new Role();
        adminRole.setId(2L);
        adminRole.setCode("admin");
        when(userMapper.selectByAccount("admin99")).thenReturn(null);
        when(roleMapper.selectByCode("admin")).thenReturn(adminRole);

        BusinessException ex = assertThrows(BusinessException.class, () -> userAdminService.create(request));

        assertEquals(403, ex.getCode());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    @DisplayName("新增用户：博主可以创建管理员账号")
    void bloggerCreateAdminSuccess() {
        loginAsBlogger(1L);
        UserCreateRequest request = new UserCreateRequest();
        request.setAccount("admin99");
        request.setPassword("abc123");
        request.setNickname("新管理员");
        request.setRoleCodes(List.of("admin"));
        Role adminRole = new Role();
        adminRole.setId(2L);
        adminRole.setCode("admin");
        when(userMapper.selectByAccount("admin99")).thenReturn(null);
        when(roleMapper.selectByCode("admin")).thenReturn(adminRole);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(9L);
            return 1;
        });

        Long id = userAdminService.create(request);

        assertEquals(9L, id);
        verify(userRoleMapper).insert(any());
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
    @DisplayName("禁用/启用：管理员不能操作客服账号（403）")
    void adminCannotDisableServiceAccount() {
        loginAs(2L);
        when(userMapper.selectById(6L)).thenReturn(userWithRole(6L, "service"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userAdminService.updateStatus(6L, 0));

        assertEquals(403, ex.getCode());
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
    @DisplayName("删除用户：管理员不能删除管理员/客服账号（403）")
    void adminCannotDeleteServiceAccount() {
        loginAs(2L);
        when(userMapper.selectById(6L)).thenReturn(userWithRole(6L, "service"));

        BusinessException ex = assertThrows(BusinessException.class, () -> userAdminService.delete(6L));

        assertEquals(403, ex.getCode());
        verify(userMapper, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("删除用户：博主可以删除管理员账号")
    void bloggerCanDeleteAdminAccount() {
        loginAsBlogger(1L);
        when(userMapper.selectById(6L)).thenReturn(userWithRole(6L, "admin"));

        userAdminService.delete(6L);

        verify(userRoleMapper).deleteByUserId(6L);
        verify(userMapper).deleteById(6L);
        verify(userAuthorityCache).evict(6L);
    }

    @Test
    @DisplayName("分配角色：原有关联先清空再写入")
    void assignRolesReplacesOldRoles() {
        loginAsBlogger(1L);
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

    @Test
    @DisplayName("分配角色：管理员不能给访客分配管理员角色（403）")
    void adminCannotAssignAdminRole() {
        loginAs(2L);
        when(userMapper.selectById(5L)).thenReturn(user());
        Role adminRole = new Role();
        adminRole.setId(2L);
        adminRole.setCode("admin");
        when(roleMapper.selectByCode("admin")).thenReturn(adminRole);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userAdminService.assignRoles(5L, List.of("admin")));

        assertEquals(403, ex.getCode());
        verify(userRoleMapper, never()).deleteByUserId(anyLong());
    }

    @Test
    @DisplayName("重置密码：管理员可以重置访客密码，且密码加密入库")
    void adminResetUserPasswordSuccess() {
        loginAs(2L);
        when(userMapper.selectById(5L)).thenReturn(user());

        userAdminService.resetPassword(5L, "newPass123");

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(userMapper).updatePassword(anyLong(), captor.capture());
        assertNotEquals("newPass123", captor.getValue());
        assertTrue(captor.getValue().startsWith("$2"));
    }

    @Test
    @DisplayName("重置密码：管理员不能重置管理员账号密码（403）")
    void adminResetAdminPasswordForbidden() {
        loginAs(2L);
        when(userMapper.selectById(6L)).thenReturn(userWithRole(6L, "admin"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userAdminService.resetPassword(6L, "newPass123"));

        assertEquals(403, ex.getCode());
        verify(userMapper, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    @DisplayName("重置密码：博主可以重置管理员/客服账号密码")
    void bloggerResetAdminPasswordSuccess() {
        loginAsBlogger(1L);
        when(userMapper.selectById(6L)).thenReturn(userWithRole(6L, "admin"));

        userAdminService.resetPassword(6L, "newPass123");

        verify(userMapper).updatePassword(anyLong(), anyString());
    }
}