package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.cache.UserAuthorityCache;
import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.UserCreateRequest;
import com.gallery.gallerybackend.dto.UserQuery;
import com.gallery.gallerybackend.dto.UserUpdateRequest;
import com.gallery.gallerybackend.dto.UserVO;
import com.gallery.gallerybackend.entity.Role;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.entity.UserRole;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.UserRoleMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.UserAdminService;
import com.gallery.gallerybackend.util.PasswordUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 用户管理实现：分页查询、增删改、禁用/启用、分配角色、重置密码。
 * 账号管理按操作者身份分权：
 * - 博主：可管理 管理员 / 客服 / 访客 账号，不能创建或修改其他博主账号；
 * - 管理员：只能管理 访客（user）账号，不能操作管理员/客服/博主账号；
 * - 其他身份：无任何管理范围（接口权限层已拦截）。
 */
@Service
public class UserAdminServiceImpl implements UserAdminService {

    private static final String ROLE_BLOGGER = "blogger";

    private static final String ROLE_ADMIN = "admin";

    private static final String ROLE_USER = "user";

    /** 博主可管理的角色范围 */
    private static final Set<String> BLOGGER_MANAGED_ROLES = Set.of(ROLE_ADMIN, "service", ROLE_USER);

    /** 管理员可管理的角色范围：仅访客 */
    private static final Set<String> ADMIN_MANAGED_ROLES = Set.of(ROLE_USER);

    private final UserMapper userMapper;

    private final RoleMapper roleMapper;

    private final UserRoleMapper userRoleMapper;

    private final UserAuthorityCache userAuthorityCache;

    public UserAdminServiceImpl(UserMapper userMapper, RoleMapper roleMapper, UserRoleMapper userRoleMapper,
                                UserAuthorityCache userAuthorityCache) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.userAuthorityCache = userAuthorityCache;
    }

    @Override
    public PageResult<UserVO> page(UserQuery query) {
        boolean blogger = isBlogger(SecurityUtils.currentUser());
        Set<String> scope = manageableRoles();
        if (!blogger) {
            // 管理员只能看到访客账号：忽略前端传入的角色条件，强制按 user 过滤
            if (query.getRole() != null && !query.getRole().isEmpty() && !scope.contains(query.getRole())) {
                return PageResult.of(new ArrayList<>(), 0, query.getPage(), query.getSize());
            }
            query.setRole(ROLE_USER);
        } else if (query.getRole() != null && !query.getRole().isEmpty() && !scope.contains(query.getRole())) {
            // 博主筛选博主账号无意义，直接返回空
            return PageResult.of(new ArrayList<>(), 0, query.getPage(), query.getSize());
        }
        List<User> users = userMapper.selectPage(query.getKeyword(), query.getRole(), query.getStatus(),
                query.getOffset(), query.getSize());
        int total = userMapper.countPage(query.getKeyword(), query.getRole(), query.getStatus());
        List<UserVO> list = new ArrayList<>();
        for (User user : users) {
            list.add(toVO(user));
        }
        return PageResult.of(list, total, query.getPage(), query.getSize());
    }

    @Override
    public UserVO detail(Long id) {
        User user = getManageableUser(id);
        return toVO(user);
    }

    @Override
    @Transactional
    public Long create(UserCreateRequest request) {
        if (userMapper.selectByAccount(request.getAccount()) != null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该账号已存在");
        }
        List<Role> roles = resolveRoles(request.getRoleCodes(), true);

        User user = new User();
        user.setAccount(request.getAccount());
        user.setPassword(PasswordUtil.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        // 主角色取第一个，用于登录身份校验；身份编号按该身份顺序生成
        user.setRole(roles.get(0).getCode());
        user.setUserCode(UserServiceImpl.nextUserCode(user.getRole(), userMapper));
        user.setAvatar(request.getAvatar());
        user.setStatus(1);
        userMapper.insert(user);

        for (Role role : roles) {
            userRoleMapper.insert(new UserRole(user.getId(), role.getId()));
        }
        return user.getId();
    }

    @Override
    @Transactional
    public void update(Long id, UserUpdateRequest request) {
        User user = getManageableUser(id);
        User update = new User();
        update.setId(id);
        update.setNickname(request.getNickname() == null ? user.getNickname() : request.getNickname());
        update.setAvatar(request.getAvatar() == null ? user.getAvatar() : request.getAvatar());
        update.setStatus(request.getStatus() == null ? user.getStatus() : request.getStatus());
        update.setRole(user.getRole());
        userMapper.update(update);
        // 昵称/头像/状态都可能变化，清掉该用户的授权缓存，下次请求重新加载
        userAuthorityCache.evict(id);
    }

    @Override
    @Transactional
    public void updateStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (SecurityUtils.currentUserId().equals(id)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能操作自己的账号状态");
        }
        if (!manageableRoles().contains(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该角色的账号");
        }
        userMapper.updateStatus(id, status);
        userAuthorityCache.evict(id);
    }

    @Override
    @Transactional
    public void assignRoles(Long id, List<String> roleCodes) {
        User user = getManageableUser(id);
        List<Role> roles = resolveRoles(roleCodes, true);
        userRoleMapper.deleteByUserId(id);
        for (Role role : roles) {
            userRoleMapper.insert(new UserRole(id, role.getId()));
        }
        // 主角色跟随第一个角色，保证登录身份校验一致
        String newRole = roles.get(0).getCode();
        User update = new User();
        update.setId(id);
        update.setNickname(user.getNickname());
        update.setAvatar(user.getAvatar());
        update.setStatus(user.getStatus());
        update.setRole(newRole);
        userMapper.update(update);
        // 身份变化时按新身份重新分配编号（例如普通用户被改为管理员 → ADxxxxxxx）
        if (!newRole.equals(user.getRole())) {
            userMapper.updateUserCode(id, UserServiceImpl.nextUserCode(newRole, userMapper));
        }
        // 角色变了，授权快照必须立刻失效，否则新权限要等 TTL 到期才生效
        userAuthorityCache.evict(id);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "新密码不能为空");
        }
        getManageableUser(id);
        userMapper.updatePassword(id, PasswordUtil.encode(rawPassword));
        userAuthorityCache.evict(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (SecurityUtils.currentUserId().equals(id)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能删除自己的账号");
        }
        getManageableUser(id);
        userRoleMapper.deleteByUserId(id);
        userMapper.deleteById(id);
        userAuthorityCache.evict(id);
    }

    /**
     * 查询目标账号，并校验当前登录者是否有权操作该账号
     */
    private User getManageableUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (!manageableRoles().contains(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该角色的账号");
        }
        return user;
    }

    private boolean isBlogger(LoginUser current) {
        if (ROLE_BLOGGER.equals(current.getRole())) {
            return true;
        }
        return current.getRoles() != null && current.getRoles().contains(ROLE_BLOGGER);
    }

    /**
     * 当前登录者可管理的角色集合（博主 > 管理员）
     */
    private Set<String> manageableRoles() {
        LoginUser current = SecurityUtils.currentUser();
        if (isBlogger(current)) {
            return BLOGGER_MANAGED_ROLES;
        }
        boolean admin = ROLE_ADMIN.equals(current.getRole())
                || (current.getRoles() != null && current.getRoles().contains(ROLE_ADMIN));
        return admin ? ADMIN_MANAGED_ROLES : Set.of();
    }

    private List<Role> resolveRoles(List<String> roleCodes, boolean checkScope) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "至少分配一个角色");
        }
        Set<String> scope = checkScope ? manageableRoles() : Set.of();
        List<Role> roles = new ArrayList<>();
        for (String code : roleCodes) {
            Role role = roleMapper.selectByCode(code);
            if (role == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "角色不存在：" + code);
            }
            if (checkScope && !scope.contains(code)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "当前身份无权分配该角色：" + code);
            }
            roles.add(role);
        }
        return roles;
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setAccount(user.getAccount());
        vo.setNickname(user.getNickname());
        vo.setUserCode(user.getUserCode());
        vo.setRole(user.getRole());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setRoleCodes(roleMapper.selectRoleCodesByUserId(user.getId()));
        return vo;
    }
}