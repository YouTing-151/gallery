package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.common.audit.Audit;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.config.CaptchaProperties;
import com.gallery.gallerybackend.dto.CaptchaVO;
import com.gallery.gallerybackend.dto.CurrentUserVO;
import com.gallery.gallerybackend.dto.LoginRequest;
import com.gallery.gallerybackend.dto.LoginResponse;
import com.gallery.gallerybackend.dto.RegisterRequest;
import com.gallery.gallerybackend.dto.UpdateNicknameRequest;
import com.gallery.gallerybackend.service.CaptchaService;
import com.gallery.gallerybackend.service.FileStorageService;
import com.gallery.gallerybackend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 认证接口：图形验证码 / 注册 / 登录 / 退出登录 / 当前用户权限
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    private final CaptchaService captchaService;

    private final CaptchaProperties captchaProperties;

    private final FileStorageService fileStorageService;

    public AuthController(UserService userService, CaptchaService captchaService,
                          CaptchaProperties captchaProperties, FileStorageService fileStorageService) {
        this.userService = userService;
        this.captchaService = captchaService;
        this.captchaProperties = captchaProperties;
        this.fileStorageService = fileStorageService;
    }

    /**
     * 获取图形验证码：返回编号与图片，答案留在服务端
     */
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.success(captchaService.generate());
    }

    /**
     * 注册：默认分配 user 角色，开启验证码时需带上验证码
     */
    @PostMapping("/register")
    @Audit(module = "认证", action = "注册")
    public Result<Long> register(@Valid @RequestBody RegisterRequest request) {
        verifyCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        return Result.success(userService.register(request));
    }

    /**
     * 登录：账号 + 密码 + 所选身份 + 验证码，成功后返回 JWT
     */
    @PostMapping("/login")
    @Audit(module = "认证", action = "登录")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        verifyCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        return Result.success(userService.login(request));
    }

    /**
     * 退出登录：服务端拉黑当前 Token，旧 Token 再用即 401
     */
    @PostMapping("/logout")
    @Audit(module = "认证", action = "退出登录")
    public Result<Void> logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7) : null;
        userService.logout(token);
        return Result.success();
    }

    /**
     * 当前登录用户信息：角色 + 权限清单
     */
    @GetMapping("/me")
    public Result<CurrentUserVO> me() {
        return Result.success(userService.currentUser());
    }

    /**
     * 修改自己的昵称：任何已登录身份都可以改自己的名字
     */
    @PutMapping("/me/nickname")
    @Audit(module = "个人资料", action = "修改昵称")
    public Result<CurrentUserVO> updateNickname(@Valid @RequestBody UpdateNicknameRequest request) {
        return Result.success(userService.updateNickname(request.getNickname()));
    }

    /**
     * 上传自己的头像：任意已登录用户都可以用（不要求管理员的 file:upload 权限）
     */
    @PostMapping("/me/avatar")
    @Audit(module = "个人资料", action = "更换头像")
    public Result<CurrentUserVO> uploadAvatar(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.store(file);
        return Result.success(userService.updateAvatar(url));
    }

    /**
     * 人机校验前置：验证码开关关闭时直接放行（便于接口测试与本地调试）
     */
    private void verifyCaptcha(String captchaId, String captchaCode) {
        if (!captchaProperties.isEnabled()) {
            return;
        }
        if (!captchaService.verify(captchaId, captchaCode)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "验证码错误或已过期，请刷新后重试");
        }
    }
}

