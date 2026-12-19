package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 管理员/博主重置指定账号的登录密码
 */
@Data
public class ResetPasswordRequest {

    @NotBlank(message = "新密码不能为空")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d_@.$!%-]{6,20}$",
            message = "密码长度 6-20 位，且必须同时包含字母和数字")
    private String password;
}