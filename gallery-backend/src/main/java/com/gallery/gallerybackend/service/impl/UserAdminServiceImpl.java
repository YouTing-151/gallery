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
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.UserAdminService;
import com.gallery.gallerybackend.util.PasswordUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户管理实现：分页查询、增删改、禁用/启用、分配角色
 */
@Service
public class UserAdminServiceImpl implements UserAdminService {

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
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    @Transactional
    public Long create(UserCreateRequest request) {
        if (userMapper.selectByAccount(request.getAccount()) != null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该账号已存在");
        }
        List<Role> roles = resolveRoles(request.getRoleCodes());

        User user = new User();
        user.setAccount(request.getAccount());
        user.setPassword(PasswordUtil.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setUserCode("TEMP");
        // 主角色取第一个，用于登录身份校验
        user.setRole(roles.get(0).getCode());
        user.setAvatar(request.getAvatar());
        user.setStatus(1);
        userMapper.insert(user);

        userMapper.updateUserCode(user.getId(), String.format("U%05d", user.getId()));
        for (Role role : roles) {
            userRoleMapper.insert(new UserRole(user.getId(), role.getId()));
        }
        return user.getId();
    }

    @Override
    @Transactional
    public void update(Long id, UserUpdateRequest request) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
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
        userMapper.updateStatus(id, status);
        userAuthorityCache.evict(id);
    }

    @Override
    @Transactional
    public void assignRoles(Long id, List<String> roleCodes) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        List<Role> roles = resolveRoles(roleCodes);
        userRoleMapper.deleteByUserId(id);
        for (Role role : roles) {
            userRoleMapper.insert(new UserRole(id, role.getId()));
        }
        // 主角色跟随第一个角色，保证登录身份校验一致
        User update = new User();
        update.setId(id);
        update.setNickname(user.getNickname());
        update.setAvatar(user.getAvatar());
        update.setStatus(user.getStatus());
        update.setRole(roles.get(0).getCode());
        userMapper.update(update);
        // 角色变了，授权快照必须立刻失效，否则新权限要等 TTL 到期才生效
        userAuthorityCache.evict(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (SecurityUtils.currentUserId().equals(id)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能删除自己的账号");
        }
        if (userMapper.selectById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        userRoleMapper.deleteByUserId(id);
        userMapper.deleteById(id);
        userAuthorityCache.evict(id);
    }

    private List<Role> resolveRoles(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "至少分配一个角色");
        }
        List<Role> roles = new ArrayList<>();
        for (String code : roleCodes) {
            Role role = roleMapper.selectByCode(code);
            if (role == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "角色不存在：" + code);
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
