package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.CurrentUserVO;
import com.gallery.gallerybackend.dto.LoginRequest;
import com.gallery.gallerybackend.dto.LoginResponse;
import com.gallery.gallerybackend.dto.RegisterRequest;

/**
 * 用户业务接口：注册 / 登录 / 退出登录 / 当前用户
 */
public interface UserService {

    /**
     * 注册：账号唯一性校验，新用户默认分配最低权限角色 user
     */
    Long register(RegisterRequest request);

    /**
     * 登录：校验账号密码与所选身份，签发 JWT
     */
    LoginResponse login(LoginRequest request);

    /**
     * 退出登录：把当前 Token 加入服务端黑名单，旧 Token 立即失效
     */
    void logout(String token);

    /**
     * 当前登录用户信息（含角色与权限清单）
     */
    CurrentUserVO currentUser();

    /** 修改当前登录用户自己的昵称 */
    CurrentUserVO updateNickname(String nickname);

    /** 修改当前登录用户自己的头像（传入上传后得到的图片地址） */
    CurrentUserVO updateAvatar(String avatarUrl);
}
