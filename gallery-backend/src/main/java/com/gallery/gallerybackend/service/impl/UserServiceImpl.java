package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.CurrentUserVO;
import com.gallery.gallerybackend.dto.LoginRequest;
import com.gallery.gallerybackend.dto.LoginResponse;
import com.gallery.gallerybackend.dto.RegisterRequest;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.entity.TokenBlacklist;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.entity.UserRole;
import com.gallery.gallerybackend.mapper.PermissionMapper;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.TokenBlacklistMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.UserRoleMapper;
import com.gallery.gallerybackend.security.JwtUtil;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.security.TokenUtil;
import com.gallery.gallerybackend.service.UserService;
import com.gallery.gallerybackend.util.PasswordUtil;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 用户业务实现：注册、登录（JWT 签发）、退出登录（令牌黑名单）、当前用户信息
 */
@Service
public class UserServiceImpl implements UserService {

    /** 注册后默认分配的最低权限角色 */
    private static final String DEFAULT_ROLE = "user";

    private final UserMapper userMapper;

    private final RoleMapper roleMapper;

    private final PermissionMapper permissionMapper;

    private final UserRoleMapper userRoleMapper;

    private final TokenBlacklistMapper tokenBlacklistMapper;

    private final JwtUtil jwtUtil;

    public UserServiceImpl(UserMapper userMapper,
                           RoleMapper roleMapper,
                           PermissionMapper permissionMapper,
                           UserRoleMapper userRoleMapper,
                           TokenBlacklistMapper tokenBlacklistMapper,
                           JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.userRoleMapper = userRoleMapper;
        this.tokenBlacklistMapper = tokenBlacklistMapper;
        this.jwtUtil = jwtUtil;
    }

    @Override
    @Transactional
    public Long register(RegisterRequest request) {
        // 1. 账号唯一性校验
        if (userMapper.selectByAccount(request.getAccount()) != null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该账号已被注册");
        }

        // 2. 组装新用户：密码 BCrypt 加盐哈希，默认最低权限角色
        Role defaultRole = roleMapper.selectByCode(DEFAULT_ROLE);
        if (defaultRole == null) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "系统未初始化默认角色");
        }

        User user = new User();
        user.setAccount(request.getAccount());
        user.setPassword(PasswordUtil.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setUserCode("TEMP");
        user.setRole(DEFAULT_ROLE);
        user.setStatus(1);
        userMapper.insert(user);

        // 3. 生成唯一身份编号 U + 主键补零，并写入用户-角色关系
        userMapper.updateUserCode(user.getId(), String.format("U%05d", user.getId()));
        userRoleMapper.insert(new UserRole(user.getId(), defaultRole.getId()));
        return user.getId();
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // 1. 按账号查询用户
        User user = userMapper.selectByAccount(request.getAccount());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号或密码错误");
        }

        // 2. 校验密码（BCrypt）
        if (!PasswordUtil.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号或密码错误");
        }

        // 3. 校验账号状态（是否被禁用/拉黑）
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，无法登录");
        }

        // 4. 身份一致性校验：所选身份必须与账号绑定主角色一致
        if (user.getRole() == null || !user.getRole().equals(request.getRole())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "选择的身份与账号不符");
        }

        // 5. 签发 JWT，并返回角色与权限清单供前端使用
        String token = jwtUtil.generate(user.getId(), user.getAccount(), user.getRole());
        List<String> roles = roleMapper.selectRoleCodesByUserId(user.getId());
        if (roles.isEmpty()) {
            roles = List.of(user.getRole());
        }
        List<String> permissions = permissionMapper.selectCodesByUserId(user.getId());

        return new LoginResponse(user.getId(), user.getAccount(), user.getNickname(), user.getUserCode(),
                user.getRole(), user.getAvatar(), token, roles, permissions);
    }

    @Override
    @Transactional
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        Claims claims;
        try {
            claims = jwtUtil.parse(token);
        } catch (Exception e) {
            // Token 本身已失效（过期/伪造），无需再拉黑
            return;
        }
        LocalDateTime expireTime = LocalDateTime.ofInstant(claims.getExpiration().toInstant(), ZoneId.systemDefault());
        TokenBlacklist record = new TokenBlacklist();
        record.setTokenHash(TokenUtil.sha256(token));
        record.setUserId(Long.valueOf(claims.getSubject()));
        record.setExpireTime(expireTime);
        tokenBlacklistMapper.insert(record);
        // 顺手清理已过期的黑名单记录，避免表无限增长
        tokenBlacklistMapper.deleteExpired(LocalDateTime.now());
    }

    @Override
    public CurrentUserVO currentUser() {
        LoginUser loginUser = SecurityUtils.currentUser();
        User user = userMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        CurrentUserVO vo = new CurrentUserVO();
        vo.setId(user.getId());
        vo.setAccount(user.getAccount());
        vo.setNickname(user.getNickname());
        vo.setUserCode(user.getUserCode());
        vo.setRole(user.getRole());
        vo.setAvatar(user.getAvatar());
        vo.setRoles(loginUser.getRoles() == null ? List.of() : loginUser.getRoles());
        vo.setPermissions(loginUser.getPermissions());
        return vo;
    }
}
