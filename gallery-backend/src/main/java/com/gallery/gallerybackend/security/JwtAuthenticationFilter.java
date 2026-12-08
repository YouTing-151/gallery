package com.gallery.gallerybackend.security;

import com.gallery.gallerybackend.cache.UserAuthority;
import com.gallery.gallerybackend.cache.UserAuthorityCache;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.mapper.PermissionMapper;
import com.gallery.gallerybackend.mapper.RoleMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.service.TokenBlacklistStore;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * JWT 认证过滤器：解析凭证 -> 校验黑名单/账号状态 -> 实时加载角色与权限 -> 写入 SecurityContext
 */
@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    private final TokenBlacklistStore tokenBlacklistStore;

    private final UserMapper userMapper;

    private final RoleMapper roleMapper;

    private final PermissionMapper permissionMapper;

    private final UserAuthorityCache userAuthorityCache;

    public JwtAuthenticationFilter(JwtUtil jwtUtil,
                                   TokenBlacklistStore tokenBlacklistStore,
                                   UserMapper userMapper,
                                   RoleMapper roleMapper,
                                   PermissionMapper permissionMapper,
                                   UserAuthorityCache userAuthorityCache) {
        this.jwtUtil = jwtUtil;
        this.tokenBlacklistStore = tokenBlacklistStore;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.userAuthorityCache = userAuthorityCache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (token == null || SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            Claims claims = jwtUtil.parse(token);
            Long userId = Long.valueOf(claims.getSubject());

            // 退出登录后的旧 Token 直接视为未认证（Redis / 数据库实现由配置决定）
            if (tokenBlacklistStore.isBlacklisted(TokenUtil.sha256(token))) {
                filterChain.doFilter(request, response);
                return;
            }

            User user = userMapper.selectById(userId);
            if (user == null || user.getStatus() == null || user.getStatus() == 0) {
                filterChain.doFilter(request, response);
                return;
            }

            // 角色与权限走热点缓存：命中不查库，角色/权限变更时会主动失效
            UserAuthority authority = userAuthorityCache.get(userId);
            if (authority == null) {
                List<String> permissions = permissionMapper.selectCodesByUserId(userId);
                List<String> roleCodes = roleMapper.selectRoleCodesByUserId(userId);
                if (roleCodes.isEmpty() && user.getRole() != null) {
                    roleCodes = List.of(user.getRole());
                }
                authority = new UserAuthority(roleCodes, permissions);
                userAuthorityCache.put(userId, authority);
            }
            List<String> permissions = authority.permissionCodes();
            List<String> roleCodes = authority.roleCodes();

            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            for (String roleCode : roleCodes) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + roleCode.toUpperCase()));
            }
            for (String code : permissions) {
                authorities.add(new SimpleGrantedAuthority(code));
            }

            LoginUser principal = new LoginUser(user.getId(), user.getAccount(), user.getNickname(),
                    user.getRole(), roleCodes, permissions);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (Exception e) {
            // Token 非法/过期：保持未认证状态，由 EntryPoint 统一返回 401
            log.debug("JWT 解析失败：{}", e.getMessage());
            SecurityContextHolder.clearContext();
        }
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length()).trim();
        }
        return null;
    }
}
