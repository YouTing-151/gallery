package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 收货地址视图对象
 */
@Data
public class AddressVO {

    private Long id;

    private String receiver;

    private String phone;

    private String detailAddress;

    private Integer isDefault;
}