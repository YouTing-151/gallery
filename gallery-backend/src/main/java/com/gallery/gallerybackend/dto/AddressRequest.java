package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 收货地址新增 / 修改请求
 */
@Data
public class AddressRequest {

    @NotBlank(message = "收货人不能为空")
    @Size(min = 2, max = 50, message = "收货人姓名长度需在 2-50 位之间")
    private String receiver;

    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请填写正确的 11 位手机号")
    private String phone;

    @NotBlank(message = "详细地址不能为空")
    @Size(min = 5, max = 255, message = "详细地址长度需在 5-255 位之间")
    private String detailAddress;

    @Min(value = 0, message = "是否默认只能是 0 或 1")
    @Max(value = 1, message = "是否默认只能是 0 或 1")
    private Integer isDefault;
}