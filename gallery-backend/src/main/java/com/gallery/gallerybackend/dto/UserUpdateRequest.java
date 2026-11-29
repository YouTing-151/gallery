package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员修改用户基本信息
 */
@Data
public class UserUpdateRequest {

    @Size(min = 2, max = 20, message = "昵称长度需在 2-20 位之间")
    private String nickname;

    private String avatar;

    @Min(value = 0, message = "状态只能是 0 或 1")
    @Max(value = 1, message = "状态只能是 0 或 1")
    private Integer status;
}
