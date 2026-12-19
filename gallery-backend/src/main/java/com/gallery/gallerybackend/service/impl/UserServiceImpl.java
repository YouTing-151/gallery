package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.CurrentUserVO;
import com.gallery.gallerybackend.dto.LoginRequest;
import com.gallery.gallerybackend.dto.LoginResponse;
import com.gallery.gallerybackend.dto.RegisterRequest;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.entity.UserRole;
import com.gallery.gallerybackend.mapper.PermissionMapper;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.UserRoleMapper;
import com.gallery.gallerybackend.security.JwtUtil;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.security.TokenUtil;
import com.gallery.gallerybackend.service.LoginAttemptService;
import com.gallery.gallerybackend.service.TokenBlacklistStore;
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

    private final TokenBlacklistStore tokenBlacklistStore;

    private final JwtUtil jwtUtil;

    private final LoginAttemptService loginAttemptService;

    public UserServiceImpl(UserMapper userMapper,
                           RoleMapper roleMapper,
                           PermissionMapper permissionMapper,
                           UserRoleMapper userRoleMapper,
                           TokenBlacklistStore tokenBlacklistStore,
                           JwtUtil jwtUtil,
                           LoginAttemptService loginAttemptService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.userRoleMapper = userRoleMapper;
        this.tokenBlacklistStore = tokenBlacklistStore;
        this.jwtUtil = jwtUtil;
        this.loginAttemptService = loginAttemptService;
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
        // 生成唯一身份编号：固定前缀 + 该身份下按创建顺序排列的 7 位序号（如 USER0000001）
        user.setUserCode(nextUserCode(DEFAULT_ROLE, userMapper));
        user.setRole(DEFAULT_ROLE);
        user.setStatus(1);
        userMapper.insert(user);

        // 写入用户-角色关系
        userRoleMapper.insert(new UserRole(user.getId(), defaultRole.getId()));
        return user.getId();
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // 0. 锁定期内直接拒绝：不查库、不校验密码，避免继续撞库
        if (loginAttemptService.isLocked(request.getAccount())) {
            throw new BusinessException(ResultCode.FORBIDDEN, lockMessage(request.getAccount()));
        }

        // 1. 按账号查询用户
        User user = userMapper.selectByAccount(request.getAccount());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, failMessage(request.getAccount()));
        }

        // 2. 校验密码（BCrypt），失败计入锁定策略
        if (!PasswordUtil.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, failMessage(request.getAccount()));
        }

        // 3. 校验账号状态（是否被禁用/拉黑）
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，无法登录");
        }

        // 4. 身份一致性校验：所选身份必须与账号绑定主角色一致
        if (user.getRole() == null || !user.getRole().equals(request.getRole())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "选择的身份与账号不符");
        }

        // 5. 登录成功：清空失败计数，签发 JWT，并返回角色与权限清单供前端使用
        loginAttemptService.clear(request.getAccount());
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
        // 写黑名单：Redis 或数据库，由 gallery.token-blacklist.mode 决定
        tokenBlacklistStore.add(TokenUtil.sha256(token), Long.valueOf(claims.getSubject()), expireTime);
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

    @Override
    @Transactional
    public CurrentUserVO updateNickname(String nickname) {
        LoginUser loginUser = SecurityUtils.currentUser();
        User user = userMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        String trimmed = nickname == null ? "" : nickname.trim();
        if (trimmed.length() < 2 || trimmed.length() > 20) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "昵称长度需在 2-20 位之间");
        }
        User update = new User();
        update.setId(user.getId());
        update.setNickname(trimmed);
        update.setAvatar(user.getAvatar());
        update.setStatus(user.getStatus());
        update.setRole(user.getRole());
        userMapper.update(update);
        return currentUser();
    }

    @Override
    @Transactional
    public CurrentUserVO updateAvatar(String avatarUrl) {
        LoginUser loginUser = SecurityUtils.currentUser();
        User user = userMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        if (avatarUrl == null || avatarUrl.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "头像地址不能为空");
        }
        String url = avatarUrl.trim();
        // 只接受本站上传接口返回的地址，避免填入任意外链
        if (!url.startsWith("/uploads/") || url.length() > 255) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "头像地址不合法");
        }
        User update = new User();
        update.setId(user.getId());
        update.setNickname(user.getNickname());
        update.setAvatar(url);
        update.setStatus(user.getStatus());
        update.setRole(user.getRole());
        userMapper.update(update);
        return currentUser();
    }

    /**
     * 身份编号前缀：博主 BG、管理员 AD、客服 SV、普通用户 USER
     */
    public static String userCodePrefix(String role) {
        return switch (role == null ? "" : role) {
            case "blogger" -> "BG";
            case "admin" -> "AD";
            case "service" -> "SV";
            default -> "USER";
        };
    }

    /**
     * 身份编号规则：固定前缀 + 该身份下按创建顺序排列的 7 位序号
     * （如第一个普通用户 USER0000001、第一个管理员 AD0000001；删除账号后序号不复用）
     */
    public static String nextUserCode(String role, UserMapper userMapper) {
        String prefix = userCodePrefix(role);
        // 锁定角色行，串行化同一身份下的编号分配（需在事务内调用）
        userMapper.lockRoleRow(role == null || role.isEmpty() ? DEFAULT_ROLE : role);
        List<String> codes = userMapper.selectUserCodesByPrefix(prefix);
        long max = 0L;
        if (codes != null) {
            for (String code : codes) {
                if (code == null || !code.startsWith(prefix)) {
                    continue;
                }
                String suffix = code.substring(prefix.length());
                try {
                    max = Math.max(max, Long.parseLong(suffix));
                } catch (NumberFormatException ignored) {
                    // 忽略无法解析的历史脏数据，不影响后续编号
                }
            }
        }
        return prefix + String.format("%07d", max + 1);
    }

    /**
     * 记录一次凭证失败；若本次达到上限则抛出锁定提示，否则保持统一错误文案不泄露账号是否存在
     */
    private String failMessage(String account) {
        loginAttemptService.recordFailure(account);
        if (loginAttemptService.isLocked(account)) {
            throw new BusinessException(ResultCode.FORBIDDEN, lockMessage(account));
        }
        return "账号或密码错误";
    }

    /**
     * 锁定提示：把剩余秒数向上取整成分钟，前端可直接提示用户
     */
    private String lockMessage(String account) {
        long remainSeconds = loginAttemptService.lockRemainSeconds(account);
        long remainMinutes = Math.max(1, (remainSeconds + 59) / 60);
        return "登录失败次数过多，账号已锁定，请 " + remainMinutes + " 分钟后再试";
    }
}
