package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 简洁用户信息：用于发起私信时搜索用户
 */
@Data
public class UserBriefVO {

    private Long id;

    /** 身份编号，如 USER0000001（重名时靠它唯一区分） */
    private String userCode;

    private String nickname;

    private String avatar;
}