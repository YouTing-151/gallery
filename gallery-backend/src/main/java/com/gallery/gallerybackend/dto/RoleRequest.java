package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 角色新增/修改
 */
@Data
public class RoleRequest {

    @NotBlank(message = "角色编码不能为空")
    @Pattern(regexp = "^[a-z][a-z0-9_]{1,19}$", message = "角色编码需为小写字母开头，2-20 位")
    private String code;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称不超过 50 字")
    private String name;

    @Size(max = 200, message = "角色说明不超过 200 字")
    private String description;
}
