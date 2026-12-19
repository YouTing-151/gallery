package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 处理举报请求：delete_comment 删除被举报评论 / ban_user 封禁被举报用户 / ignore 驳回
 */
@Data
public class ReportHandleRequest {

    @NotBlank(message = "处理动作不能为空")
    private String action;

    @Size(max = 255, message = "处理说明不超过 255 字")
    private String note;
}