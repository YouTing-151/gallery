package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.CurrentUserVO;
import com.gallery.gallerybackend.dto.LoginRequest;
import com.gallery.gallerybackend.dto.LoginResponse;
import com.gallery.gallerybackend.dto.RegisterRequest;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.mapper.PermissionMapper;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.UserRoleMapper;
import com.gallery.gallerybackend.security.JwtUtil;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.service.impl.UserServiceImpl;
import com.gallery.gallerybackend.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 认证模块单元测试：注册、登录、退出、当前用户
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private PermissionMapper permissionMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private TokenBlacklistStore tokenBlacklistStore;

    @Mock
    private LoginAttemptService loginAttemptService;

    private JwtUtil jwtUtil;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("gallery-test-secret-key-at-least-32-bytes-2026", 3600);
        userService = new UserServiceImpl(userMapper, roleMapper, permissionMapper,
                userRoleMapper, tokenBlacklistStore, jwtUtil, loginAttemptService);
    }

    private User buildUser(String role, int status) {
        User user = new User();
        user.setId(1L);
        user.setAccount("user01");
        user.setNickname("访客小林");
        user.setUserCode("U10001");
        user.setRole(role);
        user.setStatus(status);
        user.setPassword(PasswordUtil.encode("abc123"));
        return user;
    }

    @Test
    @DisplayName("注册成功：账号唯一、密码加密、默认分配 user 角色")
    void registerSuccess() {
        RegisterRequest request = new RegisterRequest();
        request.setAccount("newuser");
        request.setPassword("abc123");
        request.setNickname("新访客");

        Role role = new Role();
        role.setId(4L);
        role.setCode("user");
        when(userMapper.selectByAccount("newuser")).thenReturn(null);
        when(roleMapper.selectByCode("user")).thenReturn(role);
        when(userMapper.insert(any(com.gallery.gallerybackend.entity.User.class))).thenAnswer(invocation -> {
            com.gallery.gallerybackend.entity.User saved = invocation.getArgument(0);
            saved.setId(9L);
            return 1;
        });

        userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        User saved = captor.getValue();
        assertEquals("user", saved.getRole());
        assertEquals(1, saved.getStatus());
        // 数据库中不能出现明文密码
        org.junit.jupiter.api.Assertions.assertNotEquals("abc123", saved.getPassword());
        org.junit.jupiter.api.Assertions.assertTrue(PasswordUtil.matches("abc123", saved.getPassword()));
        assertEquals("USER0000001", saved.getUserCode());
        verify(userMapper, org.mockito.Mockito.never()).updateUserCode(anyLong(), anyString());
        verify(userRoleMapper).insert(any());
    }

    @Test
    @DisplayName("身份编号：各身份独立计数，按同前缀最大序号 +1 生成")
    void nextUserCodePerRoleSequence() {
        when(userMapper.selectUserCodesByPrefix("USER")).thenReturn(List.of("USER0000001", "USER0000003"));
        when(userMapper.selectUserCodesByPrefix("AD")).thenReturn(List.of());

        assertEquals("USER0000004", UserServiceImpl.nextUserCode("user", userMapper));
        assertEquals("AD0000001", UserServiceImpl.nextUserCode("admin", userMapper));
        assertEquals("BG", UserServiceImpl.userCodePrefix("blogger"));
        assertEquals("SV", UserServiceImpl.userCodePrefix("service"));
    }

    @Test
    @DisplayName("注册失败：账号重复")
    void registerDuplicateAccount() {
        RegisterRequest request = new RegisterRequest();
        request.setAccount("user01");
        request.setPassword("abc123");
        request.setNickname("重复账号");
        when(userMapper.selectByAccount("user01")).thenReturn(buildUser("user", 1));

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.register(request));
        assertEquals(400, ex.getCode());
    }

    @Test
    @DisplayName("注册失败：默认角色未初始化时报系统异常")
    void registerWithoutDefaultRole() {
        RegisterRequest request = new RegisterRequest();
        request.setAccount("newuser2");
        request.setPassword("abc123");
        request.setNickname("新访客2");
        when(userMapper.selectByAccount("newuser2")).thenReturn(null);
        when(roleMapper.selectByCode("user")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.register(request));
        assertEquals(500, ex.getCode());
    }

    @Test
    @DisplayName("登录成功：返回 JWT、角色与权限")
    void loginSuccess() {
        LoginRequest request = new LoginRequest();
        request.setAccount("user01");
        request.setPassword("abc123");
        request.setRole("user");

        when(userMapper.selectByAccount("user01")).thenReturn(buildUser("user", 1));
        when(roleMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("user"));
        when(permissionMapper.selectCodesByUserId(1L)).thenReturn(List.of("work:list", "like:add"));

        LoginResponse response = userService.login(request);

        assertNotNull(response.getToken());
        assertNotNull(response.getPermissions());
        assertEquals("user", response.getRole());
        assertEquals(1, response.getRoles().size());
        // Token 可被解析且主体为该用户
        assertEquals(1L, jwtUtil.getUserId(response.getToken()));
        // 登录成功必须清空该账号的失败计数
        verify(loginAttemptService).clear("user01");
    }

    @Test
    @DisplayName("登录失败：账号处于锁定期时直接拒绝，不查询数据库")
    void loginRejectedWhenLocked() {
        LoginRequest request = new LoginRequest();
        request.setAccount("user01");
        request.setPassword("abc123");
        request.setRole("user");
        when(loginAttemptService.isLocked("user01")).thenReturn(true);
        when(loginAttemptService.lockRemainSeconds("user01")).thenReturn(600L);

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(request));

        assertEquals(403, ex.getCode());
        org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("10 分钟"));
        org.mockito.Mockito.verify(userMapper, org.mockito.Mockito.never()).selectByAccount(anyString());
    }

    @Test
    @DisplayName("登录失败：累计第 5 次错误后返回锁定提示")
    void loginLocksAfterFiveFailures() {
        LoginRequest request = new LoginRequest();
        request.setAccount("user01");
        request.setPassword("wrong123");
        request.setRole("user");
        when(userMapper.selectByAccount("user01")).thenReturn(buildUser("user", 1));
        // 登录前未锁定，记录本次失败后达到上限被锁定
        when(loginAttemptService.isLocked("user01")).thenReturn(false, true);
        when(loginAttemptService.recordFailure("user01")).thenReturn(5);
        when(loginAttemptService.lockRemainSeconds("user01")).thenReturn(900L);

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(request));

        assertEquals(403, ex.getCode());
        org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("15 分钟"));
    }

    @Test
    @DisplayName("登录失败：密码错误，提示统一不泄露账号是否存在")
    void loginWrongPassword() {
        LoginRequest request = new LoginRequest();
        request.setAccount("user01");
        request.setPassword("wrong123");
        request.setRole("user");
        when(userMapper.selectByAccount("user01")).thenReturn(buildUser("user", 1));

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(request));
        assertEquals(401, ex.getCode());
        assertEquals("账号或密码错误", ex.getMessage());
    }

    @Test
    @DisplayName("登录失败：账号不存在时的提示与密码错误一致")
    void loginAccountNotExists() {
        LoginRequest request = new LoginRequest();
        request.setAccount("nobody");
        request.setPassword("abc123");
        request.setRole("user");
        when(userMapper.selectByAccount("nobody")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(request));
        assertEquals("账号或密码错误", ex.getMessage());
    }

    @Test
    @DisplayName("登录失败：所选身份与账号角色不一致")
    void loginRoleMismatch() {
        LoginRequest request = new LoginRequest();
        request.setAccount("user01");
        request.setPassword("abc123");
        request.setRole("admin");
        when(userMapper.selectByAccount("user01")).thenReturn(buildUser("user", 1));

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(request));
        assertEquals(401, ex.getCode());
        assertEquals("选择的身份与账号不符", ex.getMessage());
    }

    @Test
    @DisplayName("登录失败：账号被禁用")
    void loginDisabledUser() {
        LoginRequest request = new LoginRequest();
        request.setAccount("user01");
        request.setPassword("abc123");
        request.setRole("user");
        when(userMapper.selectByAccount("user01")).thenReturn(buildUser("user", 0));

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.login(request));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("退出登录：Token 写入服务端黑名单")
    void logoutAddsTokenToBlacklist() {
        String token = jwtUtil.generate(1L, "user01", "user");
        userService.logout(token);

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Long> userCaptor = ArgumentCaptor.forClass(Long.class);
        verify(tokenBlacklistStore).add(hashCaptor.capture(), userCaptor.capture(), any());
        assertEquals(1L, userCaptor.getValue());
        assertEquals(64, hashCaptor.getValue().length());
    }

    @Test
    @DisplayName("退出登录：非法 Token 不报 500，静默忽略")
    void logoutWithInvalidToken() {
        userService.logout("invalid-token");
        verify(tokenBlacklistStore, org.mockito.Mockito.never()).add(any(), any(), any());
    }

    @Test
    @DisplayName("当前用户接口：返回角色与权限清单")
    void currentUserReturnsPermissions() {
        LoginUser loginUser = new LoginUser(1L, "user01", "访客小林", "user",
                List.of("user"), List.of("work:list", "like:add"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null,
                        List.of(new SimpleGrantedAuthority("work:list"))));

        when(userMapper.selectById(1L)).thenReturn(buildUser("user", 1));
        CurrentUserVO vo = userService.currentUser();

        assertEquals("U10001", vo.getUserCode());
        assertEquals(List.of("work:list", "like:add"), vo.getPermissions());
        SecurityContextHolder.clearContext();
    }
}
